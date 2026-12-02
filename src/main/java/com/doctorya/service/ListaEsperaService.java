package com.doctorya.service;

import com.doctorya.dto.EspecialidadResponse;
import com.doctorya.dto.HorarioLiberadoRequest;
import com.doctorya.dto.HorarioLiberadoResponse;
import com.doctorya.dto.InscribirListaEsperaRequest;
import com.doctorya.dto.InscribirListaEsperaResponse;
import com.doctorya.dto.OfertaResponse;
import com.doctorya.dto.SolicitudListaEsperaResponse;
import com.doctorya.entity.Especialidad;
import com.doctorya.entity.EstadoHorario;
import com.doctorya.entity.EstadoOferta;
import com.doctorya.entity.EstadoSolicitud;
import com.doctorya.entity.HorarioLiberado;
import com.doctorya.entity.Medico;
import com.doctorya.entity.OfertaListaEspera;
import com.doctorya.entity.Paciente;
import com.doctorya.entity.SolicitudListaEspera;
import com.doctorya.repository.EspecialidadRepository;
import com.doctorya.repository.HorarioLiberadoRepository;
import com.doctorya.repository.IPacienteRepository;
import com.doctorya.repository.MedicoRepository;
import com.doctorya.repository.OfertaListaEsperaRepository;
import com.doctorya.repository.SolicitudListaEsperaRepository;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

// Logica de la HU06: listas de espera de citas medicas.
@Slf4j
@Service
public class ListaEsperaService {

    // Estados en los que el paciente sigue dentro de la lista.
    private static final Set<EstadoSolicitud> ACTIVAS =
            Set.of(EstadoSolicitud.EN_ESPERA, EstadoSolicitud.NOTIFICADO);
    private static final Set<EstadoHorario> HORARIO_VIGENTE =
            Set.of(EstadoHorario.DISPONIBLE, EstadoHorario.OFRECIDO, EstadoHorario.ASIGNADO);

    private final SolicitudListaEsperaRepository solicitudRepository;
    private final HorarioLiberadoRepository horarioRepository;
    private final OfertaListaEsperaRepository ofertaRepository;
    private final IPacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final EspecialidadRepository especialidadRepository;
    private final NotificacionService notificacionService;
    private final Validator validator;
    // Tiempo que tiene el paciente para aceptar o rechazar un horario (criterio 9).
    private final long minutosParaResponder;

    public ListaEsperaService(SolicitudListaEsperaRepository solicitudRepository,
                              HorarioLiberadoRepository horarioRepository,
                              OfertaListaEsperaRepository ofertaRepository,
                              IPacienteRepository pacienteRepository,
                              MedicoRepository medicoRepository,
                              EspecialidadRepository especialidadRepository,
                              NotificacionService notificacionService,
                              Validator validator,
                              @Value("${listaespera.minutos-para-responder:1440}") long minutosParaResponder) {
        this.solicitudRepository = solicitudRepository;
        this.horarioRepository = horarioRepository;
        this.ofertaRepository = ofertaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.especialidadRepository = especialidadRepository;
        this.notificacionService = notificacionService;
        this.validator = validator;
        this.minutosParaResponder = minutosParaResponder;
    }

    // ---------------------------------------------------------------
    // Especialidades
    // ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<EspecialidadResponse> listarEspecialidades() {
        return especialidadRepository.findAll(Sort.by("id")).stream()
                .map(e -> new EspecialidadResponse(e.getId(), e.getNombre()))
                .toList();
    }

    // ---------------------------------------------------------------
    // Inscripcion en la lista de espera (criterios 1 a 4)
    // ---------------------------------------------------------------

    @Transactional
    public InscribirListaEsperaResponse inscribir(InscribirListaEsperaRequest request) {
        if (!validator.validate(request).isEmpty()) {
            throw datosInvalidos();
        }
        Paciente paciente = buscarPaciente(request.getPacienteId());
        Especialidad especialidad = buscarEspecialidad(request.getEspecialidadId());
        Medico medico = request.getMedicoId() == null ? null : buscarMedico(request.getMedicoId());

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
    public SolicitudListaEsperaResponse consultar(Long id) {
        return convertirSolicitud(buscarSolicitud(id));
    }

    // El paciente sale voluntariamente de la lista.
    @Transactional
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
    public HorarioLiberadoResponse registrarHorarioLiberado(HorarioLiberadoRequest request) {
        if (!validator.validate(request).isEmpty()) {
            throw datosInvalidos();
        }
        Medico medico = buscarMedico(request.getMedicoId());
        Especialidad especialidad = buscarEspecialidad(request.getEspecialidadId());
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
    public OfertaResponse consultarOferta(Long id) {
        return convertirOferta(buscarOferta(id));
    }

    // ---------------------------------------------------------------
    // Respuesta del paciente (criterios 8, 9 y 10)
    // ---------------------------------------------------------------

    @Transactional
    public OfertaResponse aceptar(Long ofertaId) {
        OfertaListaEspera oferta = buscarOfertaPendiente(ofertaId);
        oferta.setEstado(EstadoOferta.ACEPTADA);
        oferta.setFechaRespuesta(ahora());

        // Cita confirmada: el paciente sale de la lista (criterio 10).
        SolicitudListaEspera solicitud = oferta.getSolicitud();
        solicitud.setEstado(EstadoSolicitud.ASIGNADA);
        solicitud.setFechaRetiro(ahora());

        HorarioLiberado horario = oferta.getHorario();
        horario.setEstado(EstadoHorario.ASIGNADO);

        solicitudRepository.save(solicitud);
        horarioRepository.save(horario);
        return convertirOferta(ofertaRepository.saveAndFlush(oferta));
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

    // Un paciente sigue en la lista mientras espera o tiene un horario ofrecido pendiente de respuesta.
    @Transactional(readOnly = true)
    public boolean estaActivoEnListaDeEspera(Integer pacienteId) {
        return solicitudRepository.existsByPaciente_IdAndEstadoIn(pacienteId, ACTIVAS);
    }

    // Borra el historial (solicitudes retiradas o asignadas y sus ofertas) de un paciente
    // que se elimina. Solo debe llamarse cuando el paciente ya no esta activo en la lista.
    @Transactional
    public void eliminarHistorialDelPaciente(Integer pacienteId) {
        ofertaRepository.eliminarPorPaciente(pacienteId);
        solicitudRepository.eliminarPorPaciente(pacienteId);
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
        oferta.setCanalNotificacion(NotificacionService.CANAL_SIMULADA);
        // Se guarda primero para que el mensaje lleve el numero de la oferta.
        oferta = ofertaRepository.saveAndFlush(oferta);
        oferta.setCanalNotificacion(notificacionService.notificarHorarioDisponible(oferta));
        oferta = ofertaRepository.saveAndFlush(oferta);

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

    private OfertaListaEspera buscarOfertaPendiente(Long id) {
        OfertaListaEspera oferta = buscarOferta(id);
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
        return pacienteRepository.findById(id).orElseThrow(() ->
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

    private Long idMedico(Medico medico) {
        return medico == null ? null : medico.getId();
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now();
    }

    private ResponseStatusException datosInvalidos() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos inválidos");
    }

    private SolicitudListaEsperaResponse convertirSolicitud(SolicitudListaEspera s) {
        SolicitudListaEsperaResponse r = new SolicitudListaEsperaResponse();
        r.setId(s.getId());
        r.setPacienteId(s.getPaciente().getId());
        r.setPaciente(s.getPaciente().getNombres() + " " + s.getPaciente().getApellidos());
        r.setDocumentoPaciente(s.getPaciente().getDocumento());
        r.setEspecialidadId(s.getEspecialidad().getId());
        r.setEspecialidad(s.getEspecialidad().getNombre());
        r.setMedicoId(idMedico(s.getMedico()));
        r.setMedico(s.getMedico() == null ? "Cualquier médico"
                : s.getMedico().getNombres() + " " + s.getMedico().getApellidos());
        r.setFechaInscripcion(s.getFechaInscripcion());
        r.setEstado(s.getEstado().name());
        r.setPosicion(calcularPosicion(s));
        r.setFechaRetiro(s.getFechaRetiro());
        return r;
    }

    private OfertaResponse convertirOferta(OfertaListaEspera o) {
        OfertaResponse r = new OfertaResponse();
        HorarioLiberado h = o.getHorario();
        Paciente p = o.getSolicitud().getPaciente();
        r.setId(o.getId());
        r.setHorarioId(h.getId());
        r.setSolicitudId(o.getSolicitud().getId());
        r.setPaciente(p.getNombres() + " " + p.getApellidos());
        r.setEspecialidad(h.getEspecialidad().getNombre());
        r.setMedico(h.getMedico().getNombres() + " " + h.getMedico().getApellidos());
        r.setFechaHoraCita(h.getFechaHora());
        r.setFechaLimiteRespuesta(o.getFechaLimite());
        r.setEstado(o.getEstado().name());
        r.setCanalNotificacion(o.getCanalNotificacion());
        return r;
    }
}
