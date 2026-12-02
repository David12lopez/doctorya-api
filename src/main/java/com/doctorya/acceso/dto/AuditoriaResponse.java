package com.doctorya.acceso.dto;

import java.time.LocalDateTime;

public record AuditoriaResponse(
        Long id,
        LocalDateTime fecha,
        Long administradorId,
        Long medicoId,
        String tipoCambio,
        String valorAnterior,
        String valorNuevo) {
}
