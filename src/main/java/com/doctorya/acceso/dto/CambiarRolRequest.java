package com.doctorya.acceso.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CambiarRolRequest(@NotNull @Positive Integer rolId) {
}
