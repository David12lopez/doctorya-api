package com.doctorya.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

// Nuevo texto de un registro medico. El tipo no cambia al actualizar.
@Data
@NoArgsConstructor
public class ActualizarRegistroMedicoRequest {

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 1000, message = "La descripción no puede superar 1000 caracteres")
    private String descripcion;
}
