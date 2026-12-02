package com.doctorya.services.impl;

import com.doctorya.dtos.GuardarHorarioResponse;
import com.doctorya.dtos.HorarioAtencionRequest;
import com.doctorya.dtos.HorarioAtencionResponse;
import com.doctorya.entities.HorarioAtencion;
import com.doctorya.entities.Medico;
import com.doctorya.repositories.IHorarioAtencionRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.services.IHorarioAtencionService;
import com.doctorya.services.IOcupacionCitas;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HorarioAtencionServiceImpl implements IHorarioAtencionService {

    private static final int DURACION_POR_DEFECTO = 30;

    private final IMedicoRepository medicoRepository;
    private final IHorarioAtencionRepository horarioRepository;
    private final IOcupacionCitas ocupacionCitas;
    private final Clock reloj;

    @Transactional
    @Override
    public GuardarHorarioResponse crear(Long medicoId, HorarioAtencionRequest request) {
        Medico medico = buscarMedico(medicoId);
        validar(medicoId, null, request);
        HorarioAtencion horario = new HorarioAtencion();
        horario.setMedico(medico);
        asignar(horario, request);
        return new GuardarHorarioResponse("Horario de atención creado correctamente",
                convertir(horarioRepository.saveAndFlush(horario)));
    }

    @Transactional(readOnly = true)
    @Override
    public List<HorarioAtencionResponse> listar(Long medicoId) {
        buscarMedico(medicoId);
        return horarioRepository.findByMedico_IdOrderByDiaSemanaAscHoraInicioAsc(medicoId).stream()
                .map(this::convertir).toList();
    }

    @Transactional
    @Override
    public GuardarHorarioResponse actualizar(Long medicoId, Long horarioId, HorarioAtencionRequest request) {
        buscarMedico(medicoId);
        HorarioAtencion horario = buscarHorario(medicoId, horarioId);
        rechazarSiTieneCitasFuturas(horario, "modificar");
        validar(medicoId, horarioId, request);
        asignar(horario, request);
        return new GuardarHorarioResponse("Horario de atención actualizado correctamente",
                convertir(horarioRepository.saveAndFlush(horario)));
    }

    @Transactional
    @Override
    public void eliminar(Long medicoId, Long horarioId) {
        buscarMedico(medicoId);
        HorarioAtencion horario = buscarHorario(medicoId, horarioId);
        rechazarSiTieneCitasFuturas(horario, "eliminar");
        horarioRepository.delete(horario);
    }

    // idActual es null al crear; al editar excluye al propio bloque de la busqueda de cruces.
    private void validar(Long medicoId, Long idActual, HorarioAtencionRequest r) {
        int duracion = duracionDe(r);
        if (!r.getHoraFin().isAfter(r.getHoraInicio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La hora de fin debe ser mayor que la hora de inicio");
        }
        long minutos = Duration.between(r.getHoraInicio(), r.getHoraFin()).toMinutes();
        boolean horasExactas = r.getHoraInicio().getSecond() == 0 && r.getHoraFin().getSecond() == 0;
        if (!horasExactas || minutos % duracion != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El bloque debe ser un múltiplo exacto de la duración de la cita (" + duracion + " minutos)");
        }
        boolean cruce = horarioRepository.findByMedico_IdAndDiaSemana(medicoId, r.getDiaSemana()).stream()
                .filter(h -> !h.getId().equals(idActual))
                .anyMatch(h -> r.getHoraInicio().isBefore(h.getHoraFin()) && r.getHoraFin().isAfter(h.getHoraInicio()));
        if (cruce) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El horario se cruza con otro bloque del mismo médico en ese día");
        }
    }

    private void rechazarSiTieneCitasFuturas(HorarioAtencion h, String accion) {
        if (ocupacionCitas.hayCitasFuturasEnBloque(h.getMedico().getId(), h.getDiaSemana(),
                h.getHoraInicio(), h.getHoraFin(), LocalDateTime.now(reloj))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No es posible " + accion + " el horario porque tiene citas futuras activas");
        }
    }

    private void asignar(HorarioAtencion horario, HorarioAtencionRequest r) {
        horario.setDiaSemana(r.getDiaSemana());
        horario.setHoraInicio(r.getHoraInicio());
        horario.setHoraFin(r.getHoraFin());
        horario.setDuracionCitaMin(duracionDe(r));
    }

    private int duracionDe(HorarioAtencionRequest r) {
        return r.getDuracionCitaMin() == null ? DURACION_POR_DEFECTO : r.getDuracionCitaMin();
    }

    private Medico buscarMedico(Long id) {
        return medicoRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
    }

    private HorarioAtencion buscarHorario(Long medicoId, Long horarioId) {
        return horarioRepository.findByIdAndMedico_Id(horarioId, medicoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Horario no encontrado"));
    }

    private HorarioAtencionResponse convertir(HorarioAtencion h) {
        return new HorarioAtencionResponse(h.getId(), h.getMedico().getId(), h.getDiaSemana(),
                h.getHoraInicio(), h.getHoraFin(), h.getDuracionCitaMin());
    }
}
