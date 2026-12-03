package com.doctorya.dtos.asistencia;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrarAsistenciaRequest(
        @NotBlank(message = "El resultado es obligatorio")
        @Pattern(regexp = "ASISTIO|NO_ASISTIO", message = "El resultado debe ser ASISTIO o NO_ASISTIO")
        String resultado,
        @Size(max = 255, message = "La observación no puede superar 255 caracteres")
        String observacion) {
}
