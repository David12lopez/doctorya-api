package com.doctorya.dtos;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// Especialidades que se asignan a un medico (reemplazan a las que tenia).
@Data
@NoArgsConstructor
public class EspecialidadesMedicoRequest {

    @NotEmpty(message = "Debe indicar al menos una especialidad")
    private List<@NotNull(message = "El identificador de la especialidad es obligatorio") Integer> especialidadIds;
}
