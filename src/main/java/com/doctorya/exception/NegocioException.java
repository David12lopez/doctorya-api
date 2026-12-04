package com.doctorya.exception;

// Error de negocio. Los servicios lo lanzan sin saber nada de HTTP; ApiExceptionHandler decide
// el código de respuesta según el tipo. Es sealed: añadir un tipo obliga a decidir su código.
public abstract sealed class NegocioException extends RuntimeException
        permits RecursoNoEncontradoException, SolicitudInvalidaException, ConflictoException,
                AccesoDenegadoException, NoAutenticadoException {

    protected NegocioException(String mensaje) {
        super(mensaje);
    }
}
