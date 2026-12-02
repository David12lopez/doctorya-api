package com.doctorya.acceso.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarAccesoRequest(@NotNull Boolean activo) {
}
