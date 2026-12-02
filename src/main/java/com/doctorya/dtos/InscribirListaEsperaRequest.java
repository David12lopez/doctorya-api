package com.doctorya.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;

// Datos que recibe la API para inscribir a un paciente en la lista de espera (HU06).
@Data
@NoArgsConstructor
public class InscribirListaEsperaRequest {

    @NotNull(message = "El paciente es obligatorio")
    @Positive(message = "El paciente no es válido")
    private Integer pacienteId;

    @NotNull(message = "La especialidad es obligatoria")
    @Positive(message = "La especialidad no es válida")
    private Integer especialidadId;

    // Opcional: medico con el que desea la cita.
    @Positive(message = "El médico no es válido")
    private Long medicoId;
}
