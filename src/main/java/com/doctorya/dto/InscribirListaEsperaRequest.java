package com.doctorya.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;

// Datos que recibe la API para inscribir a un paciente en la lista de espera (HU06).
@Data
@NoArgsConstructor
public class InscribirListaEsperaRequest {

    @NotNull
    @Positive
    private Integer pacienteId;

    @NotNull
    @Positive
    private Integer especialidadId;

    // Opcional: medico con el que desea la cita.
    @Positive
    private Long medicoId;
}
