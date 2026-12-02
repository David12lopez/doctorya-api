package com.doctorya.entities;

// Estados de un horario liberado.
public enum EstadoHorario {
    // Nadie lo tiene ofrecido en este momento (sin pacientes en espera).
    DISPONIBLE,
    // Ofrecido a un paciente que aun no responde.
    OFRECIDO,
    // Un paciente lo acepto.
    ASIGNADO,
    // La fecha del horario ya paso sin que nadie lo tomara.
    EXPIRADO
}
