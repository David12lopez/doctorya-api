package com.doctorya;

import com.doctorya.entities.PaisTelefono;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPaisTelefonoRepository;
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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MedicoApiTests {

    @Autowired private MockMvc mvc;
    @Autowired private IMedicoRepository medicos;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IPaisTelefonoRepository paises;

    @BeforeEach
    void prepararCatalogos() {
        medicos.deleteAll();
        TipoDocumento tipo = new TipoDocumento();
        tipo.setId(1);
        tipo.setNombre("Cédula de ciudadanía");
        tipo.setSigla("CC");
        tipos.save(tipo);
        PaisTelefono pais = new PaisTelefono();
        pais.setId(1);
        pais.setNombre("Colombia");
        pais.setIndicativoPais("+57");
        paises.save(pais);
    }

    private String datos(String documento, String registro) {
        return """
                {"nombres":"Laura","apellidos":"Gómez","tipoDocumentoId":1,
                 "numeroDocumento":"%s","correo":"medico%s@example.com","paisTelefonoId":1,
                 "telefono":"3001234567","registroMedico":"%s","formacion":"Medicina"}
                """.formatted(documento, documento, registro);
    }

    private Long crear(String documento, String registro) throws Exception {
        mvc.perform(post("/api/medicos").contentType(MediaType.APPLICATION_JSON)
                        .content(datos(documento, registro)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Médico creado"))
                .andExpect(jsonPath("$.nombre").value("Laura Gómez"));
        return medicos.findAll().stream()
                .filter(m -> m.getNumeroDocumento().equals(documento))
                .findFirst().orElseThrow().getId();
    }

    @Test
    void creaConsultaYListaConCatalogos() throws Exception {
        mvc.perform(get("/api/medicos")).andExpect(jsonPath("$", hasSize(0)));
        Long id = crear("123456", "RM-1");
        mvc.perform(get("/api/medicos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoDocumento").value("Cédula de ciudadanía"))
                .andExpect(jsonPath("$.indicativoPais").value("+57"))
                .andExpect(jsonPath("$.apellidos").value("Gómez"));
        mvc.perform(get("/api/medicos")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void putPermiteConservarDocumentoYReemplazaDatos() throws Exception {
        Long id = crear("123456", "RM-1");
        String cambios = datos("123456", "RM-1").replace("Laura", "Ana")
                .replace(",\"formacion\":\"Medicina\"", "");
        mvc.perform(put("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON).content(cambios))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Datos actualizados"))
                .andExpect(jsonPath("$", aMapWithSize(1)));
        mvc.perform(get("/api/medicos/{id}", id))
                .andExpect(jsonPath("$.nombres").value("Ana"))
                .andExpect(jsonPath("$.formacion").value(nullValue()));
    }

    @Test
    void patchConservaCamposOmitidosYLimpiaFormacion() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(patch("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"  Ana  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Datos actualizados"))
                .andExpect(jsonPath("$", aMapWithSize(1)));
        mvc.perform(get("/api/medicos/{id}", id))
                .andExpect(jsonPath("$.nombres").value("Ana"))
                .andExpect(jsonPath("$.formacion").value("Medicina"))
                .andExpect(jsonPath("$.telefono").value("3001234567"));
        mvc.perform(patch("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"formacion\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Datos actualizados"))
                .andExpect(jsonPath("$", aMapWithSize(1)));
        mvc.perform(get("/api/medicos/{id}", id))
                .andExpect(jsonPath("$.nombres").value("Ana"))
                .andExpect(jsonPath("$.formacion").value(nullValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"nombres\":null}", "{\"tipoDocumentoId\":null}",
            "{\"correo\":\"incorrecto\"}", "{\"telefono\":\"123\"}",
            "{\"tipoDocumentoId\":999}", "{\"paisTelefonoId\":999}",
            "{\"registroMedico\":\"???\"}", "{\"apellidos\":\"   \"}"})
    void patchInvalidoNoModificaDatos(String cambios) throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(patch("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON).content(cambios))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos inválidos"));
        mvc.perform(get("/api/medicos/{id}", id))
                .andExpect(jsonPath("$.nombres").value("Laura"))
                .andExpect(jsonPath("$.formacion").value("Medicina"));
    }

    @Test
    void rechazaDuplicadosAlCrearYEditar() throws Exception {
        crear("123456", "RM-1");
        Long segundo = crear("654321", "RM-2");
        mvc.perform(post("/api/medicos").contentType(MediaType.APPLICATION_JSON).content(datos("123456", "RM-3")))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/medicos/{id}", segundo).contentType(MediaType.APPLICATION_JSON)
                        .content(datos("123456", "RM-2")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Médico ya existente"));
        mvc.perform(patch("/api/medicos/{id}", segundo).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"registroMedico\":\"RM-1\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/medicos/{id}", segundo))
                .andExpect(jsonPath("$.numeroDocumento").value("654321"));
    }

    @Test
    void putExigeCamposObligatorios() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(put("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombres\":\"Ana\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eliminaYRespondeConMensaje() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(delete("/api/medicos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Médico eliminado"))
                .andExpect(jsonPath("$", aMapWithSize(1)));
        mvc.perform(get("/api/medicos/{id}", id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
        mvc.perform(delete("/api/medicos/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void actualizacionesDeMedicoInexistenteDevuelven404() throws Exception {
        mvc.perform(put("/api/medicos/999999").contentType(MediaType.APPLICATION_JSON)
                        .content(datos("123456", "RM-1"))).andExpect(status().isNotFound());
        mvc.perform(patch("/api/medicos/999999").contentType(MediaType.APPLICATION_JSON)
                        .content("{}")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void identificadoresInvalidosDevuelven400(String id) throws Exception {
        mvc.perform(get("/api/medicos/" + id)).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/medicos/" + id)).andExpect(status().isBadRequest());
        mvc.perform(put("/api/medicos/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(datos("123456", "RM-1"))).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/medicos/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    void crearConDatosInvalidosIndicaQueCamposFallaron() throws Exception {
        mvc.perform(post("/api/medicos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("Los nombres son obligatorios")))
                .andExpect(jsonPath("$.mensaje", containsString("El correo es obligatorio")))
                .andExpect(jsonPath("$.mensaje", containsString("El registro médico es obligatorio")));
    }

    @Test
    void bajaLogicaConservaDatosYOcultaElMedico() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(delete("/api/medicos/{id}", id)).andExpect(status().isOk());
        org.assertj.core.api.Assertions.assertThat(medicos.findById(id).orElseThrow().isActivo()).isFalse();
        org.assertj.core.api.Assertions.assertThat(medicos.count()).isEqualTo(1);
        mvc.perform(get("/api/medicos")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(put("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content(datos("123456", "RM-1"))).andExpect(status().isNotFound());
        mvc.perform(patch("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isNotFound());
    }

    @Test
    void inactivoSigueReservandoDocumentoYRegistro() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(delete("/api/medicos/{id}", id)).andExpect(status().isOk());
        for (String cuerpo : java.util.List.of(datos("123456", "RM-2"), datos("654321", "RM-1"))) {
            mvc.perform(post("/api/medicos").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensaje").value(cuerpo.contains("654321") ? "Registro ya asociado al médico Laura Gómez" : "Médico ya existente"));
        }
        org.assertj.core.api.Assertions.assertThat(medicos.count()).isEqualTo(1);
    }

    @Test
    void reactivaElMismoMedicoYConservaSusDatos() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(delete("/api/medicos/{id}", id)).andExpect(status().isOk());
        mvc.perform(post("/api/medicos/{id}/reactivacion", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Médico reactivado"))
                .andExpect(jsonPath("$", aMapWithSize(1)));
        mvc.perform(get("/api/medicos/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.numeroDocumento").value("123456"))
                .andExpect(jsonPath("$.registroMedico").value("RM-1"));
        mvc.perform(get("/api/medicos")).andExpect(jsonPath("$", hasSize(1)));
        org.assertj.core.api.Assertions.assertThat(medicos.count()).isEqualTo(1);
    }

    @Test
    void validaLaReactivacion() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(post("/api/medicos/{id}/reactivacion", id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El médico ya está activo"));
        mvc.perform(post("/api/medicos/999999/reactivacion")).andExpect(status().isNotFound());
        mvc.perform(post("/api/medicos/0/reactivacion")).andExpect(status().isBadRequest());
    }
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rechazaCorreoDuplicadoDeMedicoActivoOInactivo(boolean activo) throws Exception {
        Long primero = crear("123456", "RM-1");
        if (!activo) mvc.perform(delete("/api/medicos/{id}", primero)).andExpect(status().isOk());
        String cuerpo = datos("654321", "RM-2")
                .replace("medico654321@example.com", "  MEDICO123456@EXAMPLE.COM  ");
        mvc.perform(post("/api/medicos").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Correo ya asociado al médico Laura Gómez"));
        org.assertj.core.api.Assertions.assertThat(medicos.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void putYPatchNoTomanCorreoAjenoAunqueEsteInactivo(boolean activo) throws Exception {
        Long primero = crear("123456", "RM-1");
        Long segundo = crear("654321", "RM-2");
        if (!activo) mvc.perform(delete("/api/medicos/{id}", primero)).andExpect(status().isOk());
        mvc.perform(put("/api/medicos/{id}", segundo).contentType(MediaType.APPLICATION_JSON)
                .content(datos("654321", "RM-2").replace("medico654321@example.com", "medico123456@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Correo ya asociado al médico Laura Gómez"));
        mvc.perform(patch("/api/medicos/{id}", segundo).contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"MEDICO123456@EXAMPLE.COM\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Correo ya asociado al médico Laura Gómez"));
        mvc.perform(get("/api/medicos/{id}", segundo))
                .andExpect(jsonPath("$.correo").value("medico654321@example.com"));
    }

    @Test
    void permiteConservarYActualizarElCorreoPropio() throws Exception {
        Long id = crear("123456", "RM-1");
        mvc.perform(put("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content(datos("123456", "RM-1"))).andExpect(status().isOk());
        mvc.perform(patch("/api/medicos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"nuevo@example.com\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/medicos/{id}", id))
                .andExpect(jsonPath("$.correo").value("nuevo@example.com"));
    }

    @Test
    void baseDeDatosPermiteDuplicadoPeroApiLoRechaza() throws Exception {
        Long primero = crear("123456", "RM-1");
        Long segundo = crear("654321", "RM-2");
        mvc.perform(delete("/api/medicos/{id}", primero)).andExpect(status().isOk());
        var medico = medicos.findById(segundo).orElseThrow();
        medico.setCorreo("medico123456@example.com");
        medicos.saveAndFlush(medico);
        org.assertj.core.api.Assertions.assertThat(medicos.count()).isEqualTo(2);
        mvc.perform(post("/api/medicos").contentType(MediaType.APPLICATION_JSON)
                .content(datos("777777", "RM-3").replace("medico777777@example.com", "medico123456@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Correo ya asociado al médico Laura Gómez"));
    }
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void registroDuplicadoIdentificaAlMedicoEnPostPutYPatch(boolean activo) throws Exception {
        Long primero = crear("123456", "RM-1");
        Long segundo = crear("654321", "RM-2");
        if (!activo) mvc.perform(delete("/api/medicos/{id}", primero)).andExpect(status().isOk());
        for (var peticion : java.util.List.of(
                post("/api/medicos").content(datos("777777", "RM-1")),
                put("/api/medicos/{id}", segundo).content(datos("654321", "RM-1")),
                patch("/api/medicos/{id}", segundo).content("{\"registroMedico\":\"RM-1\"}"))) {
            mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.mensaje").value("Registro ya asociado al médico Laura Gómez"))
                    .andExpect(jsonPath("$", aMapWithSize(1)));
        }
    }}
