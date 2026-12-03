package com.doctorya.services.asistencia.impl;

import com.doctorya.dtos.asistencia.AsistenciaRegistradaResponse;
import com.doctorya.dtos.asistencia.CitaDelDiaResponse;
import com.doctorya.dtos.asistencia.HistorialAsistenciaResponse;
import com.doctorya.dtos.asistencia.RegistrarAsistenciaRequest;
import com.doctorya.entities.Cita;
import com.doctorya.entities.EstadoCita;
import com.doctorya.entities.asistencia.Asistencia;
import com.doctorya.repositories.IEstadoCitaRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.acceso.IAccesoMedicoRepository;
import com.doctorya.repositories.asistencia.IAsistenciaRepository;
import com.doctorya.services.asistencia.IAsistenciaService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AsistenciaServiceImpl implements IAsistenciaService {

    private static final int ESTADO_ASISTIDA = 3;
    private static final int ESTADO_NO_ASISTIO = 4;
    private static final String CANCELADA = "CANCELADA";
    private static final String PERMISO_VER_AGENDA = "AGENDA_VER";
    private static final String PERMISO_ADMINISTRAR_MEDICOS = "MEDICO_ADMINISTRAR";

    private final IAsistenciaRepository asistencias;
    private final IEstadoCitaRepository estados;
    private final IMedicoRepository medicos;
    private final IAccesoMedicoRepository accesos;
    private final Clock reloj;

    @Override
    @Transactional(readOnly = true)
    public List<CitaDelDiaResponse> citasDelDia(Long medicoId, LocalDate fecha) {
        verificarMedico(medicoId);
        LocalDate dia = fecha != null ? fecha : LocalDate.now(reloj);
        List<Cita> citas = asistencias.citasDelMedico(medicoId, dia.atStartOfDay(), dia.plusDays(1).atStartOfDay());
        Map<Long, Asistencia> registradas = registradasDe(citas);
        return citas.stream().map(c -> new CitaDelDiaResponse(
                c.getCitaId(), c.getPaciente().getId(), nombre(c.getPaciente().getNombres(), c.getPaciente().getApellidos()),
                c.getEspecialidad().getNombre(), c.getFechaHoraInicio(),
                c.getFechaHoraInicio().plusMinutes(c.getDuracionMin()), c.getEstado().getNombre(),
                registradas.containsKey(c.getCitaId()) ? registradas.get(c.getCitaId()).getResultado() : null))
                .toList();
    }

    @Override
    @Transactional
    public AsistenciaRegistradaResponse registrar(Long citaId, Long medicoId, RegistrarAsistenciaRequest request) {
        if (citaId == null || citaId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID de cita inválido");
        }
        if (medicoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere el identificador del médico");
        }
        // Se bloquea la cita: dos registros simultaneos se serializan y el segundo ve el estado ya cambiado.
        Cita cita = asistencias.bloquearCita(citaId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));

        if (!cita.getMedico().getId().equals(medicoId) || !cita.getMedico().isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo el médico de la cita puede registrar la asistencia");
        }
        if (CANCELADA.equals(cita.getEstado().getNombre())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede registrar la asistencia de una cita cancelada");
        }
        if (asistencias.existsByCita_CitaId(citaId) || cita.getEstado().getId() != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La asistencia de esta cita ya fue registrada");
        }
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (cita.getFechaHoraInicio().isAfter(ahora)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede registrar la asistencia de una cita que aún no ha comenzado");
        }

        boolean asistio = Asistencia.ASISTIO.equals(request.resultado());
        EstadoCita nuevoEstado = estados.findById(asistio ? ESTADO_ASISTIDA : ESTADO_NO_ASISTIO).orElseThrow(() ->
                new IllegalStateException("Faltan los estados ASISTIDA y NO_ASISTIO en el catálogo de citas"));

        Asistencia registro = new Asistencia();
        registro.setCita(cita);
        registro.setResultado(request.resultado());
        registro.setRegistradoPor(cita.getMedico());
        registro.setFechaRegistro(ahora);
        registro.setObservacion(request.observacion() == null || request.observacion().isBlank()
                ? null : request.observacion().trim());
        asistencias.saveAndFlush(registro);

        cita.setEstado(nuevoEstado);
        return new AsistenciaRegistradaResponse(
                asistio ? "Asistencia registrada" : "Inasistencia registrada",
                cita.getCitaId(), registro.getResultado(), nuevoEstado.getNombre(), ahora);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialAsistenciaResponse> historial(Long medicoId, Long solicitanteId, LocalDate desde,
                                                       LocalDate hasta, String resultado) {
        verificarAutorizadoParaConsultar(medicoId, solicitanteId);
        verificarMedico(medicoId);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la final");
        }
        if (resultado != null && !List.of(Asistencia.ASISTIO, Asistencia.NO_ASISTIO, SIN_REGISTRAR).contains(resultado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El resultado debe ser ASISTIO, NO_ASISTIO o SIN_REGISTRAR");
        }
        // Solo citas anteriores: nunca despues del momento actual.
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime inicio = desde != null ? desde.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0);
        LocalDateTime fin = hasta != null ? hasta.plusDays(1).atStartOfDay() : ahora;
        if (fin.isAfter(ahora)) {
            fin = ahora;
        }

        List<Cita> citas = asistencias.citasDelMedico(medicoId, inicio, fin).reversed();
        Map<Long, Asistencia> registradas = registradasDe(citas);
        return citas.stream().map(c -> {
            Asistencia a = registradas.get(c.getCitaId());
            return new HistorialAsistenciaResponse(
                    c.getCitaId(), c.getPaciente().getId(), nombre(c.getPaciente().getNombres(), c.getPaciente().getApellidos()),
                    c.getMedico().getId(), nombre(c.getMedico().getNombres(), c.getMedico().getApellidos()),
                    c.getFechaHoraInicio(), c.getEstado().getNombre(),
                    a != null ? a.getResultado() : SIN_REGISTRAR,
                    a != null ? a.getFechaRegistro() : null,
                    a != null ? a.getRegistradoPor().getId() : null,
                    a != null ? a.getObservacion() : null);
        }).filter(h -> resultado == null || resultado.equals(h.asistencia())).toList();
    }

    private Map<Long, Asistencia> registradasDe(List<Cita> citas) {
        if (citas.isEmpty()) {
            return Map.of();
        }
        return asistencias.findByCita_CitaIdIn(citas.stream().map(Cita::getCitaId).toList()).stream()
                .collect(Collectors.toMap(a -> a.getCita().getCitaId(), Function.identity()));
    }

    // Criterio 8: solo personal medico autorizado consulta el historial. Debe ser un profesional vigente (acceso
    // activo y no dado de baja) con el permiso AGENDA_VER; para ver el historial de otro profesional necesita
    // ademas MEDICO_ADMINISTRAR.
    private void verificarAutorizadoParaConsultar(Long medicoId, Long solicitanteId) {
        if (solicitanteId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere el identificador del médico");
        }
        if (!accesos.tienePermiso(solicitanteId, PERMISO_VER_AGENDA)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tiene permiso para consultar la asistencia de las citas");
        }
        if (!solicitanteId.equals(medicoId) && !accesos.tienePermiso(solicitanteId, PERMISO_ADMINISTRAR_MEDICOS)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo puede consultar el historial de asistencia de sus propias citas");
        }
    }

    private void verificarMedico(Long medicoId) {
        if (medicoId == null || medicoId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID de médico inválido");
        }
        if (!medicos.existsById(medicoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado");
        }
    }

    private static String nombre(String nombres, String apellidos) {
        return nombres + " " + apellidos;
    }
}
