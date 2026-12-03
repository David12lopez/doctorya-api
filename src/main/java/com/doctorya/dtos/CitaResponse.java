package com.doctorya.dtos;
import java.time.LocalDateTime;
public record CitaResponse(Long citaId, Integer pacienteId, String paciente, Long medicoId, String medico,
        Integer especialidadId, String especialidad, LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin,
        Integer duracionMin, Integer estadoId, String estado) {}
