package com.doctorya.dtos.asistencia;

import java.time.LocalDateTime;

// Cita de la agenda del dia. "asistencia" es ASISTIO, NO_ASISTIO o null si todavia no se registra.
public record CitaDelDiaResponse(Long citaId, Integer pacienteId, String paciente, String especialidad,
                                 LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin, String estadoCita,
                                 String asistencia) {
}
