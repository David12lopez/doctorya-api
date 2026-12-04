package com.doctorya.exception;

// La solicitud no cumple las reglas de negocio o trae datos inválidos (400).
public final class SolicitudInvalidaException extends NegocioException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
