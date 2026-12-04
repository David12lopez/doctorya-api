package com.doctorya.exception;

// Quien pide no tiene permiso para la operación (403).
public final class AccesoDenegadoException extends NegocioException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
