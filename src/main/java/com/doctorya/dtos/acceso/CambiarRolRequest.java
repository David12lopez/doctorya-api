package com.doctorya.dtos.acceso;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CambiarRolRequest(@NotNull(message = "El rol es obligatorio") @Positive(message = "El rol debe ser un número positivo") Integer rolId) {
}
