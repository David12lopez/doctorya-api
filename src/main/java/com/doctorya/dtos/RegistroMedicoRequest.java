package com.doctorya.dtos;

import com.doctorya.entities.TipoRegistroMedico;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

// Informacion medica nueva de un paciente (HU09, criterios 2 y 6).
@Data
@NoArgsConstructor
public class RegistroMedicoRequest {

    // ANTECEDENTE, ALERGIA, ENFERMEDAD u OBSERVACION.
    @NotNull(message = "El tipo de registro es obligatorio")
    private TipoRegistroMedico tipo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 1000, message = "La descripción no puede superar 1000 caracteres")
    private String descripcion;
}
