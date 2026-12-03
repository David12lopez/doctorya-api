package com.doctorya.services.impl;

import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.dtos.CrearCitaResponse;
import com.doctorya.dtos.OfertaResponse;
import com.doctorya.entities.EstadoHorario;
import com.doctorya.entities.EstadoOferta;
import com.doctorya.entities.EstadoSolicitud;
import com.doctorya.entities.HorarioLiberado;
import com.doctorya.entities.OfertaListaEspera;
import com.doctorya.entities.SolicitudListaEspera;
import com.doctorya.mappers.ListaEsperaMapper;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IHorarioLiberadoRepository;
import com.doctorya.repositories.IOfertaListaEsperaRepository;
import com.doctorya.repositories.ISolicitudListaEsperaRepository;
import com.doctorya.services.ICitaService;
import com.doctorya.services.INotificacionService;
import com.doctorya.services.OfertaListaEsperaCreada;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

// Motor de ofertas de la HU06: ofrece los horarios liberados al primer paciente que sirva y atiende su
// respuesta (aceptar, rechazar o dejar vencer). ListaEsperaServiceImpl lo usa para el resto de la lista.
@Slf4j
@Component
public class GestorOfertasListaEspera {

    private final ISolicitudListaEsperaRepository solicitudRepository;
    private final IHorarioLiberadoRepository horarioRepository;
    private final IOfertaListaEsperaRepository ofertaRepository;
    private final INotificacionService notificacionService;
    private final ICitaService citaService;
    private final ICitaRepository citaRepository;
    private final ListaEsperaMapper mapper;
    private final Clock reloj;
    private final ApplicationEventPublisher eventos;
    // Tiempo que tiene el paciente para aceptar o rechazar un horario (criterio 9).
    private final long minutosParaResponder;

    public GestorOfertasListaEspera(ISolicitudListaEsperaRepository solicitudRepository,
                                    IHorarioLiberadoRepository horarioRepository,
                                    IOfertaListaEsperaRepository ofertaRepository,
                                    INotificacionService notificacionService,
                                    ICitaService citaService,
                                    ICitaRepository citaRepository,
                                    ListaEsperaMapper mapper,
                                    Clock reloj,
                                    ApplicationEventPublisher eventos,
                                    @Value("${listaespera.minutos-para-responder:1440}") long minutosParaResponder) {
        this.solicitudRepository = solicitudRepository;
        this.horarioRepository = horarioRepository;
        this.ofertaRepository = ofertaRepository;
        this.notificacionService = notificacionService;
        this.citaService = citaService;
        this.citaRepository = citaRepository;
        this.mapper = mapper;
        this.reloj = reloj;
        this.eventos = eventos;
        this.minutosParaResponder = minutosParaResponder;
    }

    // ---------------------------------------------------------------
    // Respuesta del paciente (criterios 8, 9 y 10)
    // ---------------------------------------------------------------

    @Transactional
    public OfertaResponse aceptar(Long ofertaId) {
        OfertaListaEspera oferta = buscarOfertaPendiente(ofertaId);
        HorarioLiberado horario = oferta.getHorario();

        // Si alguien reservo ese horario mientras el paciente decidia, la oferta ya no sirve: el paciente
        // conserva su lugar en la lista y el horario deja de ofrecerse. El controlador responde 409.
        if (citaRepository.existsByMedico_IdAndFechaHoraInicioAndSlotOcupado(
                horario.getMedico().getId(), horario.getFechaHora(), 1)) {
            oferta.setEstado(EstadoOferta.VENCIDA);
            oferta.setFechaRespuesta(ahora());
            horario.setEstado(EstadoHorario.EXPIRADO);
            horarioRepository.save(horario);
            devolverALista(oferta.getSolicitud());
            return convertirOferta(ofertaRepository.saveAndFlush(oferta));
        }

        // La cita se crea con el servicio de citas (HU01), que valida horario, medico y disponibilidad.
        // Dentro de la misma transaccion: si no se puede crear, la oferta sigue pendiente.
        CrearCitaRequest cita = new CrearCitaRequest();
        cita.setPacienteId(oferta.getSolicitud().getPaciente().getId());
        cita.setMedicoId(horario.getMedico().getId());
        cita.setEspecialidadId(horario.getEspecialidad().getId());
        cita.setFechaHoraInicio(horario.getFechaHora());
        CrearCitaResponse creada = citaService.crearCita(cita);

        oferta.setEstado(EstadoOferta.ACEPTADA);
        oferta.setFechaRespuesta(ahora());

        // Cita confirmada: el paciente sale de la lista (criterio 10).
        SolicitudListaEspera solicitud = oferta.getSolicitud();
        solicitud.setEstado(EstadoSolicitud.ASIGNADA);
        solicitud.setFechaRetiro(ahora());

        horario.setEstado(EstadoHorario.ASIGNADO);

        solicitudRepository.save(solicitud);
        horarioRepository.save(horario);
        OfertaResponse respuesta = convertirOferta(ofertaRepository.saveAndFlush(oferta));
        respuesta.setCitaId(creada.citaId());
        return respuesta;
    }

    // Devuelve la nueva oferta enviada al siguiente paciente, o null si no hay mas.
    @Transactional
    public OfertaResponse rechazar(Long ofertaId) {
        OfertaListaEspera oferta = buscarOfertaPendiente(ofertaId);
        oferta.setEstado(EstadoOferta.RECHAZADA);
        oferta.setFechaRespuesta(ahora());
        ofertaRepository.saveAndFlush(oferta);
        devolverALista(oferta.getSolicitud());

        OfertaListaEspera siguiente = ofrecerASiguiente(oferta.getHorario());
        return siguiente == null ? null : convertirOferta(siguiente);
    }

    // Ofertas sin respuesta a tiempo: se vencen y el horario pasa al siguiente.
    // La ejecuta automaticamente VencimientoOfertasJob.
    @Transactional
    public int procesarOfertasVencidas() {
        List<OfertaListaEspera> vencidas =
                ofertaRepository.findByEstadoAndFechaLimiteBefore(EstadoOferta.PENDIENTE, ahora());
        for (OfertaListaEspera oferta : vencidas) {
            oferta.setEstado(EstadoOferta.VENCIDA);
            ofertaRepository.saveAndFlush(oferta);
            devolverALista(oferta.getSolicitud());
            ofrecerASiguiente(oferta.getHorario());
        }
        if (!vencidas.isEmpty()) {
            log.info("Ofertas de lista de espera vencidas: {}", vencidas.size());
        }
        return vencidas.size();
    }

    // ---------------------------------------------------------------
    // Ofertas
    // ---------------------------------------------------------------

    // Busca al primer paciente de la lista que sirva para el horario y le envia la oferta.
    public OfertaListaEspera ofrecerASiguiente(HorarioLiberado horario) {
        if (!horario.getFechaHora().isAfter(ahora())) {
            horario.setEstado(EstadoHorario.EXPIRADO);
            horarioRepository.saveAndFlush(horario);
            return null;
        }
        List<SolicitudListaEspera> candidatos = solicitudRepository.buscarCandidatos(
                horario.getEspecialidad().getId(), horario.getMedico().getId(), horario.getId());
        if (candidatos.isEmpty()) {
            horario.setEstado(EstadoHorario.DISPONIBLE);
            horarioRepository.saveAndFlush(horario);
            return null;
        }

        SolicitudListaEspera solicitud = candidatos.getFirst();
        LocalDateTime limite = ahora().plusMinutes(minutosParaResponder);
        // El plazo nunca puede pasar de la hora de la cita.
        if (limite.isAfter(horario.getFechaHora())) {
            limite = horario.getFechaHora();
        }

        OfertaListaEspera oferta = new OfertaListaEspera();
        oferta.setHorario(horario);
        oferta.setSolicitud(solicitud);
        oferta.setFechaEnvio(ahora());
        oferta.setFechaLimite(limite);
        oferta.setEstado(EstadoOferta.PENDIENTE);
        oferta.setCanalNotificacion(notificacionService.canalPrevisto());
        // Se guarda primero para que el mensaje lleve el numero de la oferta.
        oferta = ofertaRepository.saveAndFlush(oferta);
        // El aviso sale despues del commit (EnvioOfertaListaEspera), no dentro de la transaccion.
        eventos.publishEvent(new OfertaListaEsperaCreada(oferta.getId()));

        solicitud.setEstado(EstadoSolicitud.NOTIFICADO);
        solicitudRepository.saveAndFlush(solicitud);
        horario.setEstado(EstadoHorario.OFRECIDO);
        horarioRepository.saveAndFlush(horario);
        return oferta;
    }

    public void ofrecerHorariosSinCandidatos(Integer especialidadId) {
        horarioRepository.findByEspecialidad_IdAndEstadoAndFechaHoraAfterOrderByFechaHoraAsc(
                        especialidadId, EstadoHorario.DISPONIBLE, ahora())
                .forEach(this::ofrecerASiguiente);
    }

    // Quien rechaza o no responde conserva su lugar en la lista.
    private void devolverALista(SolicitudListaEspera solicitud) {
        if (solicitud.getEstado() == EstadoSolicitud.NOTIFICADO) {
            solicitud.setEstado(EstadoSolicitud.EN_ESPERA);
            solicitudRepository.saveAndFlush(solicitud);
        }
    }

    // Bloquea la fila de la oferta hasta terminar la transaccion: si dos personas (o el job de
    // vencimiento) responden a la vez, la segunda espera, ve que ya no esta pendiente y recibe 409.
    private OfertaListaEspera buscarOfertaPendiente(Long id) {
        if (id == null || id <= 0) {
            throw datosInvalidos();
        }
        OfertaListaEspera oferta = ofertaRepository.buscarParaActualizar(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Oferta no encontrada"));
        if (oferta.getEstado() != EstadoOferta.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La oferta ya no está disponible");
        }
        if (oferta.getFechaLimite().isBefore(ahora())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El tiempo para responder la oferta ya venció");
        }
        return oferta;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    private ResponseStatusException datosInvalidos() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos inválidos");
    }

    private OfertaResponse convertirOferta(OfertaListaEspera o) {
        return mapper.aRespuesta(o);
    }
}
