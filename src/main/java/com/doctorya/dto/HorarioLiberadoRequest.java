package com.doctorya.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Datos de un horario que se libero (por ejemplo, una cita cancelada).
@Data
@NoArgsConstructor
public class HorarioLiberadoRequest {

    @NotNull
    @Positive
    private Long medicoId;

    @NotNull
    @Positive
    private Integer especialidadId;

    // Formato: 2026-12-15T09:30:00
    @NotNull
    @Future
    private LocalDateTime fechaHora;
}
