package com.doctorya.exception;

import com.doctorya.dtos.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.stream.Collectors;

// Centraliza las respuestas de error de los controladores.
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    // Campos que incumplen las reglas del @Valid: informa que campo fallo.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarCamposInvalidos(
            MethodArgumentNotValidException exception
    ) {
        // En citas, cualquier error de fecha usa un único mensaje.
        if (exception.getBindingResult().getTarget() instanceof com.doctorya.dtos.CrearCitaRequest
                && exception.getBindingResult().hasFieldErrors("fechaHoraInicio")) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Fecha inválida"));
        }
        String mensaje = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining("; "));

        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(mensaje.isEmpty() ? "Datos inválidos" : mensaje));
    }

    // Atiende JSON incorrecto e IDs no numericos.
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ErrorResponse> manejarDatosInvalidos() {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse("Datos inválidos"));
    }

    // Errores de negocio de los servicios: el tipo de excepcion define el codigo HTTP.
    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<ErrorResponse> manejarNegocio(NegocioException exception) {
        HttpStatus estado = switch (exception) {
            case RecursoNoEncontradoException e -> HttpStatus.NOT_FOUND;
            case SolicitudInvalidaException e -> HttpStatus.BAD_REQUEST;
            case ConflictoException e -> HttpStatus.CONFLICT;
            case AccesoDenegadoException e -> HttpStatus.FORBIDDEN;
            case NoAutenticadoException e -> HttpStatus.UNAUTHORIZED;
        };
        return ResponseEntity.status(estado).body(new ErrorResponse(exception.getMessage()));
    }

    // Errores con estado propio lanzados por Spring u otras capas web.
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