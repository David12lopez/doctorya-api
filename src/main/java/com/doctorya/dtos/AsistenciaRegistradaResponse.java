package com.doctorya.dtos;

import java.time.LocalDateTime;

public record AsistenciaRegistradaResponse(String mensaje, Long citaId, String resultado, String estadoCita,
                                           LocalDateTime fechaRegistro) {
}
