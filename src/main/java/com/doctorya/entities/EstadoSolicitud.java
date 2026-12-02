package com.doctorya.entities;

// Estados de una solicitud en la lista de espera.
public enum EstadoSolicitud {
    // Esperando que se libere un horario.
    EN_ESPERA,
    // Se le ofrecio un horario y aun no responde.
    NOTIFICADO,
    // Acepto un horario; queda retirado de la lista.
    ASIGNADA,
    // El paciente se retiro voluntariamente de la lista.
    CANCELADA
}
