package com.doctorya.dtos.acceso;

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
