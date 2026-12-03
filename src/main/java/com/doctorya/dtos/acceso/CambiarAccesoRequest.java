package com.doctorya.dtos.acceso;

import jakarta.validation.constraints.NotNull;

public record CambiarAccesoRequest(@NotNull(message = "El campo activo es obligatorio") Boolean activo) {
}
