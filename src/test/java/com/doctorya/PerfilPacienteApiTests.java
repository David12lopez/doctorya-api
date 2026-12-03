package com.doctorya;

import com.doctorya.entities.Paciente;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.IOfertaListaEsperaRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.ISolicitudListaEsperaRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// HU08 - Editar informacion del perfil del paciente.
@SpringBootTest
@AutoConfigureMockMvc
class PerfilPacienteApiTests {

    private static final String RUTA = "/api/pacientes/{id}/perfil";
    private static final String ENCABEZADO = "X-Paciente-Id";

    @Autowired private MockMvc mvc;
    @Autowired private IPacienteRepository pacientes;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private ISolicitudListaEsperaRepository solicitudes;
    @Autowired private IOfertaListaEsperaRepository ofertas;

    private Integer anaId;
    private Integer luisId;

    @BeforeEach
    void preparar() {
        ofertas.deleteAll();
        solicitudes.deleteAll();
        pacientes.deleteAll();
        TipoDocumento cc = new TipoDocumento();
        cc.setId(1);
        cc.setNombre("Cédula de ciudadanía");
        cc.setSigla("CC");
        tipos.save(cc);
        anaId = guardarPaciente("Ana", "1000001", "ana@correo.com", cc);
        luisId = guardarPaciente("Luis", "1000002", "luis@correo.com", cc);
    }

    private Integer guardarPaciente(String nombre, String documento, String email, TipoDocumento tipo) {
        Paciente p = new Paciente();
        p.setNombres(nombre);
        p.setApellidos("Gómez");
        p.setTipoDocumento(tipo);
        p.setDocumento(documento);
        p.setFechaNacimiento(LocalDate.of(1995, 4, 20));
        p.setTelefono("3001234567");
        p.setEmail(email);
        p.setDireccion("Calle 10 # 20-30");
        return pacientes.save(p).getId();
    }

    private String perfil(String nombres, String apellidos, String email, String telefono, String direccion) {
        return """
                {"nombres":%s,"apellidos":%s,"email":%s,"telefono":%s,"direccion":%s}
                """.formatted(json(nombres), json(apellidos), json(email), json(telefono), json(direccion));
    }

    private String json(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    private String perfilValido() {
        return perfil("Ana María", "Gómez Ruiz", "ana.maria@correo.com", "3109876543", "Carrera 7 # 45-10");
    }

    // ---------- Consultar el perfil (criterio 1) ----------

    @Test
    void elPacienteConsultaSuPerfil() throws Exception {
        mvc.perform(get(RUTA, anaId).header(ENCABEZADO, anaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(anaId))
                .andExpect(jsonPath("$.nombres").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@correo.com"))
                .andExpect(jsonPath("$.tipoDocumento").value("CC"))
                .andExpect(jsonPath("$.documento").value("1000001"));
    }

    // ---------- Actualizacion exitosa (criterios 2, 3, 7 y 10) ----------

    @Test
    void actualizaElPerfilYConfirmaElCambio() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId)
                        .contentType(MediaType.APPLICATION_JSON).content(perfilValido()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("La información del perfil fue actualizada exitosamente"))
                .andExpect(jsonPath("$.camposActualizados",
                        contains("nombres", "apellidos", "email", "telefono", "direccion")))
                .andExpect(jsonPath("$.perfil.nombres").value("Ana María"))
                .andExpect(jsonPath("$.perfil.email").value("ana.maria@correo.com"));

        // Criterio 10: el cambio se ve de inmediato al consultar el perfil y en la base.
        mvc.perform(get(RUTA, anaId).header(ENCABEZADO, anaId))
                .andExpect(jsonPath("$.telefono").value("3109876543"))
                .andExpect(jsonPath("$.direccion").value("Carrera 7 # 45-10"));
        Paciente enBase = pacientes.findById(anaId).orElseThrow();
        assertThat(enBase.getApellidos()).isEqualTo("Gómez Ruiz");
        assertThat(enBase.getDocumento()).isEqualTo("1000001");
    }

    @Test
    void soloInformaLosCamposQueCambiaron() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "ana@correo.com", "3115550000", "Calle 10 # 20-30")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camposActualizados", contains("telefono")));
    }

    @Test
    void sinCambiosLoIndica() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "ana@correo.com", "3001234567", "Calle 10 # 20-30")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("No hay cambios para guardar; el perfil se mantiene igual"))
                .andExpect(jsonPath("$.camposActualizados", hasSize(0)));
    }

    @Test
    void laDireccionEsOpcionalYSePuedeBorrar() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "ana@correo.com", "3001234567", "  ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil.direccion").value(nullValue()));
    }

    @Test
    void quitaEspaciosAlInicioYAlFinal() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("  Ana  ", " Gómez ", "ana@correo.com", "3001234567", " Calle 10 # 20-30 ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camposActualizados", hasSize(0)));
    }

    // ---------- Validaciones (criterios 4, 5, 6 y 8) ----------

    @Test
    void camposObligatoriosVaciosIndicanQueCorregir() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("", null, "", " ", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("Los nombres son obligatorios")))
                .andExpect(jsonPath("$.mensaje", containsString("Los apellidos son obligatorios")))
                .andExpect(jsonPath("$.mensaje", containsString("El email es obligatorio")))
                .andExpect(jsonPath("$.mensaje", containsString("El teléfono es obligatorio")));
        assertThat(pacientes.findById(anaId).orElseThrow().getNombres()).isEqualTo("Ana");
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-es-correo", "ana@correo", "ana@@correo.com", "ana correo@x.com", "@correo.com"})
    void rechazaEmailConFormatoInvalido(String email) throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", email, "3001234567", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El email no tiene un formato válido"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "30012345678", "300-123-45", "telefono"})
    void rechazaTelefonoInvalido(String telefono) throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "ana@correo.com", telefono, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El teléfono debe tener entre 7 y 10 dígitos"));
    }

    @Test
    void rechazaEmailDeOtroPaciente() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "luis@correo.com", "3001234567", null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("El email ya está registrado por otro paciente; ingrese un email diferente"));
        assertThat(pacientes.findById(anaId).orElseThrow().getEmail()).isEqualTo("ana@correo.com");
    }

    @Test
    void rechazaEmailDeUnPacienteDadoDeBaja() throws Exception {
        mvc.perform(delete("/api/pacientes/{id}", luisId)).andExpect(status().isNoContent());
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "luis@correo.com", "3001234567", null)))
                .andExpect(status().isConflict());
    }

    @Test
    void textoQueSuperaElLimite() throws Exception {
        String largo = "a".repeat(151);
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId).contentType(MediaType.APPLICATION_JSON)
                        .content(perfil("Ana", "Gómez", "ana@correo.com", "3001234567", largo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La dirección no puede superar 150 caracteres"));
    }

    @Test
    void jsonMalFormadoDevuelve400() throws Exception {
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombres\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos inválidos"));
    }

    // ---------- Proteccion del perfil (criterio 9) ----------

    @Test
    void sinIdentificarseDevuelve401() throws Exception {
        mvc.perform(get(RUTA, anaId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje", containsString("X-Paciente-Id")));
        mvc.perform(put(RUTA, anaId).contentType(MediaType.APPLICATION_JSON).content(perfilValido()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void otroPacienteNoPuedeVerNiEditarElPerfil() throws Exception {
        mvc.perform(get(RUTA, anaId).header(ENCABEZADO, luisId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo el titular puede consultar o modificar este perfil"));
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, luisId)
                        .contentType(MediaType.APPLICATION_JSON).content(perfilValido()))
                .andExpect(status().isForbidden());
        assertThat(pacientes.findById(anaId).orElseThrow().getNombres()).isEqualTo("Ana");
    }

    @Test
    void encabezadoNoNumericoDevuelve400() throws Exception {
        mvc.perform(get(RUTA, anaId).header(ENCABEZADO, "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void perfilInexistenteODadoDeBajaDevuelve404() throws Exception {
        mvc.perform(get(RUTA, 99999).header(ENCABEZADO, 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Paciente no encontrado"));
        mvc.perform(delete("/api/pacientes/{id}", anaId)).andExpect(status().isNoContent());
        mvc.perform(put(RUTA, anaId).header(ENCABEZADO, anaId)
                        .contentType(MediaType.APPLICATION_JSON).content(perfilValido()))
                .andExpect(status().isNotFound());
    }
}
