package com.doctorya.dtos;

import java.time.LocalDateTime;

// Datos que lleva la confirmacion de una cita (correo y SMS).
// No depende de la entidad Cita: se arma con valores simples.
public record ConfirmacionCita(
        String nombrePaciente,
        String correoPaciente,
        String telefonoPaciente,
        String especialidad,
        String nombreMedico,
        LocalDateTime fechaHora
) {
}
