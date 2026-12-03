package com.doctorya.dtos.asistencia;

import java.time.LocalDateTime;

// Cita anterior con su estado de asistencia. "asistencia" es ASISTIO, NO_ASISTIO o SIN_REGISTRAR.
public record HistorialAsistenciaResponse(Long citaId, Integer pacienteId, String paciente, Long medicoId,
                                          String medico, LocalDateTime fechaHoraInicio, String estadoCita,
                                          String asistencia, LocalDateTime fechaRegistro, Long registradoPor,
                                          String observacion) {
}
