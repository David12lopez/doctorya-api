package com.doctorya;

import com.doctorya.dtos.ErrorResponse;
import com.doctorya.exception.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import com.doctorya.exception.AccesoDenegadoException;
import com.doctorya.exception.ConflictoException;
import com.doctorya.exception.NegocioException;
import com.doctorya.exception.NoAutenticadoException;
import com.doctorya.exception.RecursoNoEncontradoException;
import com.doctorya.exception.SolicitudInvalidaException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

// Pruebas unitarias del manejador global de errores: no levantan Spring ni la base de datos.
class ApiExceptionHandlerTests {

    private static final int CLAVE_DUPLICADA = 1062;
    private static final int REGISTROS_ASOCIADOS = 1451;

    private final ApiExceptionHandler manejador = new ApiExceptionHandler();

    private static DataIntegrityViolationException integridad(int codigoMySql) {
        return new DataIntegrityViolationException("error de integridad",
                new RuntimeException("envoltura", new SQLException("detalle", "23000", codigoMySql)));
    }

    @Test
    void claveDuplicadaDevuelve409() {
        ResponseEntity<ErrorResponse> respuesta = manejador.manejarIntegridad(integridad(CLAVE_DUPLICADA));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getMensaje()).isNotBlank();
    }

    @Test
    void registroConDatosAsociadosDevuelve409() {
        ResponseEntity<ErrorResponse> respuesta = manejador.manejarIntegridad(integridad(REGISTROS_ASOCIADOS));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getMensaje()).isNotBlank();
    }

    @Test
    void duplicadoYAsociadosTienenMensajesDistintos() {
        String duplicado = manejador.manejarIntegridad(integridad(CLAVE_DUPLICADA)).getBody().getMensaje();
        String asociados = manejador.manejarIntegridad(integridad(REGISTROS_ASOCIADOS)).getBody().getMensaje();

        assertThat(duplicado).isNotEqualTo(asociados);
    }

    @Test
    void otraRestriccionDevuelve500SinExponerElDetalle() {
        ResponseEntity<ErrorResponse> respuesta = manejador.manejarIntegridad(integridad(1048));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(respuesta.getBody().getMensaje()).isEqualTo("Error interno del servidor");
    }

    @Test
    void integridadSinSqlExceptionDevuelve500() {
        ResponseEntity<ErrorResponse> respuesta =
                manejador.manejarIntegridad(new DataIntegrityViolationException("sin causa SQL"));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void cadaErrorDeNegocioTieneSuCodigoHttp() {
        assertThat(codigo(new RecursoNoEncontradoException("x"))).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(codigo(new SolicitudInvalidaException("x"))).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(codigo(new ConflictoException("x"))).isEqualTo(HttpStatus.CONFLICT);
        assertThat(codigo(new AccesoDenegadoException("x"))).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(codigo(new NoAutenticadoException("x"))).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void elErrorDeNegocioConservaSuMensaje() {
        ResponseEntity<ErrorResponse> respuesta =
                manejador.manejarNegocio(new RecursoNoEncontradoException("Paciente no encontrado"));

        assertThat(respuesta.getBody().getMensaje()).isEqualTo("Paciente no encontrado");
    }

    private HttpStatus codigo(NegocioException e) {
        return HttpStatus.valueOf(manejador.manejarNegocio(e).getStatusCode().value());
    }

    @Test
    void errorDeNegocioConservaEstadoYMensaje() {
        ResponseEntity<ErrorResponse> respuesta = manejador.manejarErrorDeNegocio(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado"));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(respuesta.getBody().getMensaje()).isEqualTo("Paciente no encontrado");
    }

    @Test
    void errorDeNegocioSinMotivoUsaMensajeGenerico() {
        ResponseEntity<ErrorResponse> respuesta =
                manejador.manejarErrorDeNegocio(new ResponseStatusException(HttpStatus.CONFLICT));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody().getMensaje()).isEqualTo("Error en la solicitud");
    }

    @Test
    void jsonIlegibleDevuelve400() {
        ResponseEntity<ErrorResponse> respuesta = manejador.manejarDatosInvalidos();

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respuesta.getBody().getMensaje()).isEqualTo("Datos inválidos");
    }
}
