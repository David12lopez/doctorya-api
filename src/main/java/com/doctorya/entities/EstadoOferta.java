package com.doctorya.entities;

// Estados de la oferta de un horario a un paciente.
public enum EstadoOferta {
    PENDIENTE,
    ACEPTADA,
    RECHAZADA,
    // El paciente no respondio dentro del tiempo establecido.
    VENCIDA
}
