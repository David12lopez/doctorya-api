package com.doctorya.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

// Bloque de atencion semanal de un medico. Formato de las horas: 08:00
@Data
@NoArgsConstructor
public class HorarioAtencionRequest {

    @NotNull(message = "El día de la semana es obligatorio")
    @Min(value = 1, message = "El día de la semana debe estar entre 1 (lunes) y 7 (domingo)")
    @Max(value = 7, message = "El día de la semana debe estar entre 1 (lunes) y 7 (domingo)")
    private Integer diaSemana;

    @NotNull(message = "La hora de inicio es obligatoria")
    private LocalTime horaInicio;

    @NotNull(message = "La hora de fin es obligatoria")
    private LocalTime horaFin;

    // Opcional: si no se envia, cada cita dura 30 minutos.
    @Min(value = 5, message = "La duración de la cita debe estar entre 5 y 240 minutos")
    @Max(value = 240, message = "La duración de la cita debe estar entre 5 y 240 minutos")
    private Integer duracionCitaMin;
}
