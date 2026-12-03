package com.doctorya.entities;

// Resultado del envio de un recordatorio.
public enum EstadoRecordatorio {
    // Entregado al servidor de correo o al proveedor de SMS.
    ENVIADO,
    // Sin servidor de correo o proveedor de SMS configurado: el mensaje quedo en el log.
    SIMULADO,
    // El envio fallo; queda el detalle para revisarlo y se reintenta hasta el maximo configurado (criterio 7).
    FALLIDO,
    // El paciente no tiene registrado el dato de contacto de ese canal.
    SIN_CONTACTO
}
