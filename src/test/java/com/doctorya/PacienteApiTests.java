package com.doctorya;

import com.doctorya.entities.Especialidad;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.IOfertaListaEsperaRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PacienteApiTests {

    @Autowired private MockMvc mvc;
    @Autowired private IPacienteRepository pacientes;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IEspecialidadRepository especialidades;
    @Autowired private ISolicitudListaEsperaRepository solicitudes;
    @Autowired private IOfertaListaEsperaRepository ofertas;

    // La base H2 de pruebas arranca sin catalogos: se cargan aqui.
    @BeforeEach
    void prepararCatalogos() {
        ofertas.deleteAll();
        solicitudes.deleteAll();
        pacientes.deleteAll();
        guardarTipo(1, "Cédula de ciudadanía", "CC");
        guardarTipo(4, "Tarjeta de identidad", "TI");
        Especialidad especialidad = new Especialidad();
        especialidad.setId(1);
        especialidad.setNombre("Medicina general");
        especialidades.save(especialidad);
    }

    private void guardarTipo(int id, String nombre, String sigla) {
        TipoDocumento tipo = new TipoDocumento();
        tipo.setId(id);
        tipo.setNombre(nombre);
        tipo.setSigla(sigla);
        tipos.save(tipo);
    }

    private String datos(int tipoId, String documento, String email) {
        return """
                {"nombres":"Ana","apellidos":"Gómez","tipoDocumento":{"id":%d},
                 "documento":"%s","fechaNacimiento":"1995-04-20","telefono":"3001234567",
                 "email":"%s","direccion":"Calle 10 # 20-30"}
                """.formatted(tipoId, documento, email);
    }

    // Crea un paciente por la API y devuelve su id.
    private Integer crear(int tipoId, String documento, String email) throws Exception {
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(tipoId, documento, email)))
                .andExpect(status().isCreated());
        return pacientes.findAll().stream()
                .filter(p -> p.getEmail().equals(email))
                .findFirst().orElseThrow().getId();
    }

    // ---------- Creacion exitosa (201) ----------

    @Test
    void creaPacienteYDevuelveElTipoDeDocumentoCompleto() throws Exception {
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "123456789", "ana@correo.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombres").value("Ana"))
                .andExpect(jsonPath("$.tipoDocumento.sigla").value("CC"))
                .andExpect(jsonPath("$.tipoDocumento.nombre").value("Cédula de ciudadanía"));
    }

    @Test
    void consultaPorIdYListaPacientes() throws Exception {
        mvc.perform(get("/api/pacientes")).andExpect(jsonPath("$", hasSize(0)));
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(get("/api/pacientes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@correo.com"));
        mvc.perform(get("/api/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    // ---------- Duplicados (409) ----------

    @Test
    void mismoTipoYDocumentoDevuelve409() throws Exception {
        crear(1, "123456789", "ana@correo.com");
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "123456789", "otro@correo.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ya existe un paciente con ese tipo y número de documento"));
    }

    @Test
    void mismoDocumentoConOtroTipoSiSePermite() throws Exception {
        crear(1, "123456789", "ana@correo.com");
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(4, "123456789", "otro@correo.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoDocumento.sigla").value("TI"));
    }

    @Test
    void emailDuplicadoDevuelve409() throws Exception {
        crear(1, "123456789", "ana@correo.com");
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "987654321", "ana@correo.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un paciente con ese email"));
    }

    @Test
    void putRechazaDocumentoDeOtroPacientePeroPermiteElPropio() throws Exception {
        crear(1, "123456789", "ana@correo.com");
        Integer segundo = crear(1, "987654321", "luis@correo.com");

        mvc.perform(put("/api/pacientes/{id}", segundo).contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "123456789", "luis@correo.com")))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/pacientes/{id}", segundo).contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "987654321", "luis@correo.com")))
                .andExpect(status().isOk());
    }

    // ---------- Datos invalidos (400) ----------

    @Test
    void datosInvalidosAlCrearDevuelven400ConMensajes() throws Exception {
        String malos = """
                {"nombres":"","apellidos":"Gómez","tipoDocumento":{"id":1},
                 "documento":"ab","fechaNacimiento":"2090-01-01","telefono":"123",
                 "email":"no-es-correo"}
                """;
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON).content(malos))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("Los nombres son obligatorios")))
                .andExpect(jsonPath("$.mensaje", containsString("El email no tiene un formato válido")))
                .andExpect(jsonPath("$.mensaje",
                        containsString("La fecha de nacimiento debe ser una fecha pasada")));
        mvc.perform(get("/api/pacientes")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void sinTipoDeDocumentoDevuelve400() throws Exception {
        String sinTipo = """
                {"nombres":"Ana","apellidos":"Gómez","documento":"123456789",
                 "fechaNacimiento":"1995-04-20","telefono":"3001234567",
                 "email":"ana@correo.com"}
                """;
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON).content(sinTipo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El tipo de documento es obligatorio"));
    }

    @Test
    void tipoDeDocumentoInexistenteDevuelve400() throws Exception {
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(99, "123456789", "ana@correo.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El tipo de documento no es válido"));
    }

    @Test
    void putExigeTodosLosCampos() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(put("/api/pacientes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"Ana\"}"))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"email\":\"incorrecto\"}", "{\"telefono\":\"abc\"}",
            "{\"nombres\":\"   \"}", "{\"tipoDocumento\":{\"id\":99}}"})
    void patchInvalidoDevuelve400YNoModificaDatos(String cambios) throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(patch("/api/pacientes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(cambios))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/pacientes/{id}", id))
                .andExpect(jsonPath("$.nombres").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@correo.com"));
    }

    @Test
    void patchValidoActualizaSoloLoEnviado() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(patch("/api/pacientes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direccion\":\"Nueva direccion\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Nueva direccion"))
                .andExpect(jsonPath("$.nombres").value("Ana"));
    }

    // ---------- Paciente inexistente (404) ----------

    @Test
    void pacienteInexistenteDevuelve404ConMensaje() throws Exception {
        mvc.perform(get("/api/pacientes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Paciente no encontrado"));
        mvc.perform(put("/api/pacientes/999999").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "123456789", "ana@correo.com")))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/pacientes/999999").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/pacientes/999999"))
                .andExpect(status().isNotFound());
    }

    // ---------- Eliminacion ----------

    @Test
    void eliminaPacienteYLuegoDevuelve404() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/pacientes/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void darDeBajaAPacienteQueSeRetiroDeLaListaConservaSuHistorico() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        Long solicitudId = inscribirEnListaDeEspera(id);
        mvc.perform(delete("/api/listas-espera/{id}", solicitudId)).andExpect(status().isOk());

        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNoContent());

        mvc.perform(get("/api/pacientes/{id}", id)).andExpect(status().isNotFound());
        Paciente enBaja = pacientes.findById(id).orElseThrow();
        assertThat(enBaja.isActivo()).isFalse();
        assertThat(enBaja.getFechaBaja()).isNotNull();
        assertThat(solicitudes.count()).isEqualTo(1);
    }

    @Test
    void elListadoNoIncluyePacientesDadosDeBaja() throws Exception {
        Integer ana = crear(1, "123456789", "ana@correo.com");
        crear(1, "987654321", "luis@correo.com");
        mvc.perform(delete("/api/pacientes/{id}", ana)).andExpect(status().isNoContent());

        mvc.perform(get("/api/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("luis@correo.com"));
    }

    @Test
    void darDeBajaDosVecesDevuelve404LaSegundaVez() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void reactivaAUnPacienteDadoDeBaja() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNoContent());

        mvc.perform(post("/api/pacientes/{id}/reactivacion", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.fechaBaja").value(nullValue()));

        mvc.perform(get("/api/pacientes/{id}", id)).andExpect(status().isOk());
    }

    @Test
    void reactivarUnPacienteActivoDevuelve409() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(post("/api/pacientes/{id}/reactivacion", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El paciente ya está activo"));
    }

    @Test
    void reactivarUnPacienteInexistenteDevuelve404() throws Exception {
        mvc.perform(post("/api/pacientes/999999/reactivacion"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Paciente no encontrado"));
    }

    @Test
    void registrarConDatosDeUnPacienteDadoDeBajaSugiereReactivarlo() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNoContent());

        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "123456789", "otro@correo.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("dado de baja")))
                .andExpect(jsonPath("$.mensaje", containsString("/api/pacientes/" + id + "/reactivacion")));
        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(1, "555555555", "ana@correo.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("dado de baja")));
    }

    @Test
    void noSePuedeInscribirEnListaDeEsperaAUnPacienteDadoDeBaja() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        mvc.perform(delete("/api/pacientes/{id}", id)).andExpect(status().isNoContent());

        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":%d,\"especialidadId\":1}".formatted(id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Paciente no encontrado"));
    }

    @Test
    void elClienteNoPuedeCrearUnPacienteYaDadoDeBaja() throws Exception {
        String conBaja = datos(1, "123456789", "ana@correo.com")
                .replace("{", "{\"activo\":false,\"fechaBaja\":\"2026-01-01T00:00:00\",");

        mvc.perform(post("/api/pacientes").contentType(MediaType.APPLICATION_JSON).content(conBaja))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.fechaBaja").value(nullValue()));
    }

    @Test
    void noEliminaPacienteActivoEnListaDeEspera() throws Exception {
        Integer id = crear(1, "123456789", "ana@correo.com");
        inscribirEnListaDeEspera(id);

        mvc.perform(delete("/api/pacientes/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        "No es posible eliminar al paciente porque está activo en una lista de espera"));

        mvc.perform(get("/api/pacientes/{id}", id)).andExpect(status().isOk());
        assertThat(solicitudes.count()).isEqualTo(1);
    }

    // Inscribe al paciente en la lista de espera de Medicina general y devuelve el id de la solicitud.
    private Long inscribirEnListaDeEspera(Integer pacienteId) throws Exception {
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":%d,\"especialidadId\":1}".formatted(pacienteId)))
                .andExpect(status().isCreated());
        return solicitudes.findAll().getFirst().getId();
    }
}
