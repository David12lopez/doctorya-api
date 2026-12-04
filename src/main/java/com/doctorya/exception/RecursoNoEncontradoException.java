package com.doctorya.exception;

// El recurso pedido no existe (404).
public final class RecursoNoEncontradoException extends NegocioException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
