package com.doctorya.dtos;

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

    @NotNull(message = "El médico es obligatorio")
    @Positive(message = "El médico no es válido")
    private Long medicoId;

    @NotNull(message = "La especialidad es obligatoria")
    @Positive(message = "La especialidad no es válida")
    private Integer especialidadId;

    // Formato: 2026-12-15T09:30:00
    @NotNull(message = "La fecha y hora son obligatorias")
    @Future(message = "La fecha y hora deben ser futuras")
    private LocalDateTime fechaHora;
}
