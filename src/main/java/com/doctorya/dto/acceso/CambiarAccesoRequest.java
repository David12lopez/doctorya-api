package com.doctorya.dto.acceso;

import jakarta.validation.constraints.NotNull;

public record CambiarAccesoRequest(@NotNull(message = "El campo activo es obligatorio") Boolean activo) {
}
