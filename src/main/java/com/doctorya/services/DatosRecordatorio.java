package com.doctorya.services;

import java.time.LocalDateTime;

// Datos que lleva un recordatorio de cita (HU04, criterio 4). Se arma con valores simples
// para que la plantilla no dependa de las entidades.
public record DatosRecordatorio(
        String nombrePaciente,
        String correoPaciente,
        String telefonoPaciente,
        String especialidad,
        String nombreMedico,
        LocalDateTime fechaHora
) {
}
