package com.doctorya.exception;

import com.doctorya.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;

// Centraliza las respuestas de error de los controladores.
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    // Atiende campos invalidos, JSON incorrecto e IDs no numericos.
    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ErrorResponse> manejarDatosInvalidos() {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse("Datos inválidos"));
    }

    // Conserva el estado y el mensaje definidos por el servicio.
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> manejarErrorDeNegocio(
            ResponseStatusException exception
    ) {
        String mensaje = exception.getReason();

        if (mensaje == null) {
            mensaje = "Error en la solicitud";
        }

        return ResponseEntity
                .status(exception.getStatusCode())
                .body(new ErrorResponse(mensaje));
    }

    // Atiende restricciones de la base de datos al guardar.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridad(
            DataIntegrityViolationException exception
    ) {
        // MySQL usa el codigo 1062 para una clave duplicada.
        // Cubre solicitudes simultaneas que intentan registrar lo mismo.
        Throwable causa = exception;

        while (causa != null) {
            if (causa instanceof SQLException sqlException
                    && sqlException.getErrorCode() == 1062) {
                return ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body(new ErrorResponse("Registro ya existente"));
            }

            if (causa instanceof SQLException sqlException
                    && sqlException.getErrorCode() == 1451) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(new ErrorResponse("No es posible eliminar el registro porque tiene información asociada"));
            }

            causa = causa.getCause();
        }

        // Otras restricciones no deben confundirse con un duplicado.
        log.error("Error de integridad al guardar datos", exception);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Error interno del servidor"));
    }
}