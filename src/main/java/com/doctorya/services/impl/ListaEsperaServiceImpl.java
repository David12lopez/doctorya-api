package com.doctorya.services.impl;

import com.doctorya.services.IListaEsperaService;
import com.doctorya.services.ICitaService;
import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.dtos.CrearCitaResponse;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.services.INotificacionService;
import com.doctorya.services.OfertaListaEsperaCreada;
import com.doctorya.dtos.EspecialidadResponse;
import com.doctorya.dtos.HorarioLiberadoRequest;
import com.doctorya.dtos.HorarioLiberadoResponse;
import com.doctorya.dtos.InscribirListaEsperaRequest;
import com.doctorya.dtos.InscribirListaEsperaResponse;
import com.doctorya.dtos.OfertaResponse;
import com.doctorya.dtos.SolicitudListaEsperaResponse;
import com.doctorya.entities.Especialidad;
import com.doctorya.entities.EstadoHorario;
import com.doctorya.entities.EstadoOferta;
import com.doctorya.entities.EstadoSolicitud;
import com.doctorya.entities.HorarioLiberado;
import com.doctorya.entities.Medico;
import com.doctorya.entities.OfertaListaEspera;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.SolicitudListaEspera;
import com.doctorya.mappers.ListaEsperaMapper;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IHorarioLiberadoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IOfertaListaEsperaRepository;
import com.doctorya.repositories.ISolicitudListaEsperaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

// Logica de la HU06: listas de espera de citas medicas.
@Slf4j
@Service
public class ListaEsperaServiceImpl implements IListaEsperaService {

    // Estados en los que el paciente sigue dentro de la lista.
    private static final Set<EstadoSolicitud> ACTIVAS =
            Set.of(EstadoSolicitud.EN_ESPERA, EstadoSolicitud.NOTIFICADO);
    private static final Set<EstadoHorario> HORARIO_VIGENTE =
            Set.of(EstadoHorario.DISPONIBLE, EstadoHorario.OFRECIDO, EstadoHorario.ASIGNADO);

    private final ISolicitudListaEsperaRepository solicitudRepository;
    private final IHorarioLiberadoRepository horarioRepository;
    private final IOfertaListaEsperaRepository ofertaRepository;
    private final IPacienteRepository pacienteRepository;
    private final IMedicoRepository medicoRepository;
    private final IEspecialidadRepository especialidadRepository;
    private final INotificacionService notificacionService;
    private final ICitaService citaService;
    private final ICitaRepository citaRepository;
    private final IMedicoEspecialidadRepository medicoEspecialidadRepository;
    private final ListaEsperaMapper mapper;
    private final Clock reloj;
    private final ApplicationEventPublisher eventos;
    // Tiempo que tiene el paciente para aceptar o rechazar un horario (criterio 9).
    private final long minutosParaResponder;

    public ListaEsperaServiceImpl(ISolicitudListaEsperaRepository solicitudRepository,
                              IHorarioLiberadoRepository horarioRepository,
                              IOfertaListaEsperaRepository ofertaRepository,
                              IPacienteRepository pacienteRepository,
                              IMedicoRepository medicoRepository,
                              IEspecialidadRepository especialidadRepository,
                              INotificacionService notificacionService,
                              ICitaService citaService,
                              ICitaRepository citaRepository,
                              IMedicoEspecialidadRepository medicoEspecialidadRepository,
                              ListaEsperaMapper mapper,
                              Clock reloj,
                              ApplicationEventPublisher eventos,
                              @Value("${listaespera.minutos-para-responder:1440}") long minutosParaResponder) {
        this.solicitudRepository = solicitudRepository;
        this.horarioRepository = horarioRepository;
        this.ofertaRepository = ofertaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.especialidadRepository = especialidadRepository;
        this.notificacionService = notificacionService;
        this.citaService = citaService;
        this.citaRepository = citaRepository;
        this.medicoEspecialidadRepository = medicoEspecialidadRepository;
        this.mapper = mapper;
        this.reloj = reloj;
        this.eventos = eventos;
        this.minutosParaResponder = minutosParaResponder;
    }

    // ---------------------------------------------------------------
    // Especialidades
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    @Override
    public List<EspecialidadResponse> listarEspecialidades() {
        return especialidadRepository.findAll(Sort.by("id")).stream()
                .map(e -> new EspecialidadResponse(e.getId(), e.getNombre()))
                .toList();
    }

    // ---------------------------------------------------------------
    // Inscripcion en la lista de espera (criterios 1 a 4)
    // ---------------------------------------------------------------

    @Transactional
    @Override
    public InscribirListaEsperaResponse inscribir(InscribirListaEsperaRequest request) {
        Paciente paciente = buscarPaciente(request.getPacienteId());
        Especialidad especialidad = buscarEspecialidad(request.getEspecialidadId());
        Medico medico = request.getMedicoId() == null ? null : buscarMedico(request.getMedicoId());
        if (medico != null) {
            validarQueAtiendeLaEspecialidad(medico, especialidad);
        }

        // Un paciente no puede estar dos veces en la misma lista.
        boolean yaInscrito = solicitudRepository
                .findByPaciente_IdAndEstadoIn(paciente.getId(), ACTIVAS).stream()
                .anyMatch(s -> s.getEspecialidad().getId().equals(especialidad.getId())
                        && Objects.equals(idMedico(s.getMedico()), idMedico(medico)));
        if (yaInscrito) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El paciente ya está en esta lista de espera");
        }

        SolicitudListaEspera solicitud = new SolicitudListaEspera();
        solicitud.setPaciente(paciente);
        solicitud.setEspecialidad(especialidad);
        solicitud.setMedico(medico);
        // La fecha de inscripcion define el orden de la lista (criterios 3 y 4).
        solicitud.setFechaInscripcion(ahora());
        solicitud.setEstado(EstadoSolicitud.EN_ESPERA);
        SolicitudListaEspera guardada = solicitudRepository.saveAndFlush(solicitud);

        // Si ya habia un horario liberado sin interesados, se ofrece de inmediato.
        ofrecerHorariosSinCandidatos(especialidad.getId());

        return new InscribirListaEsperaResponse("Paciente inscrito en la lista de espera",
                guardada.getId(), calcularPosicion(guardada));
    }

    // Lista ordenada por fecha de inscripcion; filtros opcionales.
    @Transactional(readOnly = true)
    @Override
    public List<SolicitudListaEsperaResponse> listar(Integer especialidadId, Long medicoId) {
        List<SolicitudListaEspera> solicitudes = especialidadId == null
                ? solicitudRepository.findByEstadoInOrderByFechaInscripcionAscIdAsc(ACTIVAS)
                : solicitudRepository.findByEspecialidad_IdAndEstadoInOrderByFechaInscripcionAscIdAsc(
                        especialidadId, ACTIVAS);
        return solicitudes.stream()
                // Con medico: quienes lo eligieron y quienes aceptan cualquier medico.
                .filter(s -> medicoId == null || s.getMedico() == null
                        || s.getMedico().getId().equals(medicoId))
                .map(this::convertirSolicitud)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public SolicitudListaEsperaResponse consultar(Long id) {
        return convertirSolicitud(buscarSolicitud(id));
    }

    // El paciente sale voluntariamente de la lista.
    @Transactional
    @Override
    public void cancelar(Long id) {
        SolicitudListaEspera solicitud = buscarSolicitud(id);
        if (!ACTIVAS.contains(solicitud.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La solicitud ya no está en la lista de espera");
        }
        // Si tenia un horario ofrecido, se libera para el siguiente paciente.
        var ofertaPendiente = ofertaRepository
                .findFirstBySolicitud_IdAndEstado(id, EstadoOferta.PENDIENTE);
        solicitud.setEstado(EstadoSolicitud.CANCELADA);
        solicitud.setFechaRetiro(ahora());
        solicitudRepository.saveAndFlush(solicitud);
        ofertaPendiente.ifPresent(oferta -> {
            oferta.setEstado(EstadoOferta.RECHAZADA);
            oferta.setFechaRespuesta(ahora());
            ofertaRepository.saveAndFlush(oferta);
            ofrecerASiguiente(oferta.getHorario());
        });
    }

    // ---------------------------------------------------------------
    // Horario liberado y notificacion (criterios 5, 6 y 7)
    // ---------------------------------------------------------------

    // Lo llama quien cancela una cita (modulo de citas) o un administrador.
    @Transactional
    @Override
    public HorarioLiberadoResponse registrarHorarioLiberado(HorarioLiberadoRequest request) {
        Medico medico = buscarMedico(request.getMedicoId());
        Especialidad especialidad = buscarEspecialidad(request.getEspecialidadId());
        validarQueAtiendeLaEspecialidad(medico, especialidad);
        if (horarioRepository.existsByMedico_IdAndFechaHoraAndEstadoIn(
                medico.getId(), request.getFechaHora(), HORARIO_VIGENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El horario ya fue registrado");
        }

        HorarioLiberado horario = new HorarioLiberado();
        horario.setMedico(medico);
        horario.setEspecialidad(especialidad);
        horario.setFechaHora(request.getFechaHora());
        horario.setEstado(EstadoHorario.DISPONIBLE);
        horario.setFechaRegistro(ahora());
        horario = horarioRepository.saveAndFlush(horario);

        OfertaListaEspera oferta = ofrecerASiguiente(horario);
        String mensaje = oferta == null
                ? "Horario registrado. No hay pacientes en espera para este horario"
                : "Horario ofrecido al primer paciente de la lista de espera";
        return new HorarioLiberadoResponse(mensaje, horario.getId(), horario.getEstado().name(),
                oferta == null ? null : convertirOferta(oferta));
    }

    @Transactional(readOnly = true)
    @Override
    public OfertaResponse consultarOferta(Long id) {
        return convertirOferta(buscarOferta(id));
    }

    // ---------------------------------------------------------------
    // Respuesta del paciente (criterios 8, 9 y 10)
    // ---------------------------------------------------------------

    @Transactional
    @Override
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
    @Override
    public OfertaResponse rechazar(Long ofertaId) {
        OfertaListaEspera oferta = buscarOfertaPendiente(ofertaId);
        oferta.setEstado(EstadoOferta.RECHAZADA);
        oferta.setFechaRespuesta(ahora());
        ofertaRepository.saveAndFlush(oferta);
        devolverALista(oferta.getSolicitud());

        OfertaListaEspera siguiente = ofrecerASiguiente(oferta.getHorario());
        return siguiente == null ? null : convertirOferta(siguiente);
    }

    // Un paciente sigue en la lista mientras espera o tiene un horario ofrecido pendiente de respuesta.
    @Transactional(readOnly = true)
    @Override
    public boolean estaActivoEnListaDeEspera(Integer pacienteId) {
        return solicitudRepository.existsByPaciente_IdAndEstadoIn(pacienteId, ACTIVAS);
    }

    // Ofertas sin respuesta a tiempo: se vencen y el horario pasa al siguiente.
    // La ejecuta automaticamente VencimientoOfertasJob.
    @Transactional
    @Override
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
    // Auxiliares
    // ---------------------------------------------------------------

    // Busca al primer paciente de la lista que sirva para el horario y le envia la oferta.
    private OfertaListaEspera ofrecerASiguiente(HorarioLiberado horario) {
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

    private void ofrecerHorariosSinCandidatos(Integer especialidadId) {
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

    // Lugar del paciente entre las solicitudes activas de la misma especialidad.
    private Integer calcularPosicion(SolicitudListaEspera solicitud) {
        if (!ACTIVAS.contains(solicitud.getEstado())) {
            return null;
        }
        List<SolicitudListaEspera> fila = solicitudRepository
                .findByEspecialidad_IdAndEstadoInOrderByFechaInscripcionAscIdAsc(
                        solicitud.getEspecialidad().getId(), ACTIVAS);
        for (int i = 0; i < fila.size(); i++) {
            if (fila.get(i).getId().equals(solicitud.getId())) {
                return i + 1;
            }
        }
        return null;
    }

    private Paciente buscarPaciente(Integer id) {
        return pacienteRepository.findByIdAndActivoTrue(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado"));
    }

    private Medico buscarMedico(Long id) {
        return medicoRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
    }

    private Especialidad buscarEspecialidad(Integer id) {
        return especialidadRepository.findById(id).orElseThrow(this::datosInvalidos);
    }

    private SolicitudListaEspera buscarSolicitud(Long id) {
        if (id == null || id <= 0) {
            throw datosInvalidos();
        }
        return solicitudRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));
    }

    private OfertaListaEspera buscarOferta(Long id) {
        if (id == null || id <= 0) {
            throw datosInvalidos();
        }
        return ofertaRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Oferta no encontrada"));
    }

    // La especialidad debe estar asignada al medico (HU11).
    private void validarQueAtiendeLaEspecialidad(Medico medico, Especialidad especialidad) {
        if (!medicoEspecialidadRepository.existsByMedico_IdAndEspecialidad_Id(medico.getId(), especialidad.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El médico no atiende la especialidad seleccionada");
        }
    }

    private Long idMedico(Medico medico) {
        return medico == null ? null : medico.getId();
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    private ResponseStatusException datosInvalidos() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos inválidos");
    }

    private SolicitudListaEsperaResponse convertirSolicitud(SolicitudListaEspera s) {
        return mapper.aRespuesta(s, calcularPosicion(s));
    }

    private OfertaResponse convertirOferta(OfertaListaEspera o) {
        return mapper.aRespuesta(o);
    }
}
