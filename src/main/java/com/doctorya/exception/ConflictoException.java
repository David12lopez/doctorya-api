package com.doctorya.exception;

// La operación choca con el estado actual de los datos (409).
public final class ConflictoException extends NegocioException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
