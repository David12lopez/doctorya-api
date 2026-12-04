package com.doctorya.exception;

// No se pudo identificar a quien pide (401).
public final class NoAutenticadoException extends NegocioException {

    public NoAutenticadoException(String mensaje) {
        super(mensaje);
    }
}
