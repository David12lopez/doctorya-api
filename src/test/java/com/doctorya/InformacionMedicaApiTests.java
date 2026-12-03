package com.doctorya;

import com.doctorya.dtos.acceso.AccesoResponse;
import com.doctorya.entities.Paciente;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.IRegistroMedicoRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import com.doctorya.services.acceso.IAccesoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de HU09: informacion medica de los pacientes. Los permisos de cada medico (HU12) se simulan.
@SpringBootTest
@AutoConfigureMockMvc
class InformacionMedicaApiTests {

    private static final String VER = "INFO_MEDICA_VER";
    private static final String ESCRIBIR = "INFO_MEDICA_ESCRIBIR";

    @Autowired private MockMvc mvc;
    @Autowired private DatosDePrueba datos;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IPacienteRepository pacientes;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IRegistroMedicoRepository registros;
    @MockitoBean private IAccesoService accesoService;

    private Long laura;   // puede ver y escribir
    private Long carlos;  // puede ver y escribir
    private Integer ana;
    private Integer luis;

    @BeforeEach
    void preparar() {
        limpiar();
        datos.catalogos();
        laura = datos.crearMedico("Laura", "1000001", "RM-A");
        carlos = datos.crearMedico("Carlos", "1000002", "RM-B");
        darPermisos(laura, VER, ESCRIBIR);
        darPermisos(carlos, VER, ESCRIBIR);
        ana = crearPaciente("Ana", "111222333");
        luis = crearPaciente("Luis", "444555666");
    }

    @AfterEach
    void limpiar() {
        registros.deleteAll();
        pacientes.deleteAll();
        medicos.deleteAll();
    }

    private void darPermisos(Long medicoId, String... permisos) {
        when(accesoService.consultarAcceso(medicoId))
                .thenReturn(new AccesoResponse(medicoId, "MEDICO", permisos.length > 0, List.of(permisos)));
    }

    private Integer crearPaciente(String nombre, String documento) {
        Paciente p = new Paciente();
        p.setNombres(nombre);
        p.setApellidos("Gómez");
        p.setTipoDocumento(tipos.findById(1).orElseThrow());
        p.setDocumento(documento);
        p.setFechaNacimiento(LocalDate.of(1990, 1, 1));
        p.setTelefono("3001234567");
        p.setEmail(nombre.toLowerCase() + documento + "@correo.com");
        return pacientes.save(p).getId();
    }

    private String registro(String tipo, String descripcion) {
        return "{\"tipo\":\"%s\",\"descripcion\":\"%s\"}".formatted(tipo, descripcion);
    }

    private Long registrar(Integer paciente, Long medico, String tipo, String descripcion) throws Exception {
        MvcResult r = mvc.perform(post("/api/pacientes/{id}/informacion-medica", paciente)
                        .header("X-Medico-Id", medico)
                        .contentType(MediaType.APPLICATION_JSON).content(registro(tipo, descripcion)))
                .andExpect(status().isCreated()).andReturn();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(r.getResponse().getContentAsString());
        assertThat(m.find()).isTrue();
        return Long.valueOf(m.group(1));
    }

    @Test
    void registraInformacionMedicaConFechaYResponsable() throws Exception {
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana)
                        .header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "Penicilina")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Información médica registrada correctamente"))
                .andExpect(jsonPath("$.registro.pacienteId").value(ana))
                .andExpect(jsonPath("$.registro.tipo").value("ALERGIA"))
                .andExpect(jsonPath("$.registro.descripcion").value("Penicilina"))
                .andExpect(jsonPath("$.registro.version").value(1))
                .andExpect(jsonPath("$.registro.vigente").value(true))
                .andExpect(jsonPath("$.registro.medicoId").value(laura))
                .andExpect(jsonPath("$.registro.medico").value("Laura Pérez"))
                .andExpect(jsonPath("$.registro.fechaRegistro").isNotEmpty());
    }

    @Test
    void aceptaLosCuatroTiposYLosConsultaAsociadosAlPaciente() throws Exception {
        registrar(ana, laura, "ANTECEDENTE", "Cirugía de apéndice");
        registrar(ana, laura, "ALERGIA", "Penicilina");
        registrar(ana, laura, "ENFERMEDAD", "Hipertensión");
        registrar(ana, laura, "OBSERVACION", "Control en 3 meses");
        registrar(luis, laura, "ALERGIA", "Polen");

        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", carlos))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
        mvc.perform(get("/api/pacientes/{id}/informacion-medica", luis).header("X-Medico-Id", carlos))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].descripcion").value("Polen"));
    }

    @Test
    void sinEncabezadoDelMedicoDevuelve400() throws Exception {
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "Penicilina")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Se requiere el identificador del médico"));
        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana))
                .andExpect(status().isBadRequest());
        assertThat(registros.count()).isZero();
    }

    @Test
    void soloQuienTienePermisoDeEscrituraPuedeRegistrarYActualizar() throws Exception {
        Long soloLectura = datos.crearMedico("Marta", "1000003", "RM-C");
        darPermisos(soloLectura, VER);
        Long registroId = registrar(ana, laura, "ALERGIA", "Penicilina");

        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", soloLectura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "Polen")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tiene permiso para acceder a la información médica"));
        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", ana, registroId).header("X-Medico-Id", soloLectura)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Cambio\"}"))
                .andExpect(status().isForbidden());
        // Pero si puede consultar.
        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", soloLectura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void sinPermisoDeLecturaNoSeConsultaNiSeVeElHistorial() throws Exception {
        Long recepcion = datos.crearMedico("Rosa", "1000004", "RM-D");
        darPermisos(recepcion);   // acceso desactivado o rol sin informacion medica: permisos vacios
        Long registroId = registrar(ana, laura, "ALERGIA", "Penicilina");

        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", recepcion))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/pacientes/{id}/informacion-medica/{r}/historial", ana, registroId)
                        .header("X-Medico-Id", recepcion))
                .andExpect(status().isForbidden());
    }

    @Test
    void medicoInexistenteDevuelve404() throws Exception {
        when(accesoService.consultarAcceso(anyLong()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));

        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
    }

    @Test
    void validaLosCamposObligatorios() throws Exception {
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", org.hamcrest.Matchers.containsString("La descripción es obligatoria")))
                .andExpect(jsonPath("$.mensaje", org.hamcrest.Matchers.containsString("El tipo de registro es obligatorio")));
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "   ")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "x".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La descripción no puede superar 1000 caracteres"));
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("RECETA", "algo")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos inválidos"));
        assertThat(registros.count()).isZero();
    }

    @Test
    void pacienteInexistenteODadoDeBajaDevuelve404() throws Exception {
        mvc.perform(post("/api/pacientes/999999/informacion-medica").header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "Polen")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Paciente no encontrado"));
        mvc.perform(get("/api/pacientes/999999/informacion-medica").header("X-Medico-Id", laura))
                .andExpect(status().isNotFound());

        registrar(ana, laura, "ALERGIA", "Penicilina");
        Paciente enBaja = pacientes.findById(ana).orElseThrow();
        enBaja.setActivo(false);
        pacientes.save(enBaja);
        mvc.perform(post("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(registro("ALERGIA", "Polen")))
                .andExpect(status().isNotFound());
        // Su historia medica se conserva y sigue pudiendo consultarse.
        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void actualizarCreaUnaVersionNuevaYConservaLaAnterior() throws Exception {
        Long original = registrar(ana, laura, "ENFERMEDAD", "Hipertensión leve");

        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", ana, original).header("X-Medico-Id", carlos)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Hipertensión controlada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Información médica actualizada correctamente"))
                .andExpect(jsonPath("$.registro.version").value(2))
                .andExpect(jsonPath("$.registro.vigente").value(true))
                .andExpect(jsonPath("$.registro.tipo").value("ENFERMEDAD"))
                .andExpect(jsonPath("$.registro.medico").value("Carlos Pérez"));

        // La consulta normal solo muestra la version vigente.
        mvc.perform(get("/api/pacientes/{id}/informacion-medica", ana).header("X-Medico-Id", laura))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].descripcion").value("Hipertensión controlada"));
        assertThat(registros.findById(original).orElseThrow().isVigente()).isFalse();
    }

    @Test
    void elHistorialMuestraCadaVersionConSuFechaYSuResponsable() throws Exception {
        Long original = registrar(ana, laura, "ENFERMEDAD", "Hipertensión leve");
        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", ana, original).header("X-Medico-Id", carlos)
                .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Hipertensión moderada\"}"));
        Long segunda = registros.findAll().stream().filter(r -> r.getVersion() == 2).findFirst().orElseThrow().getId();
        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", ana, segunda).header("X-Medico-Id", laura)
                .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Hipertensión controlada\"}"))
                .andExpect(status().isOk());

        // El historial se puede pedir desde cualquiera de las versiones.
        mvc.perform(get("/api/pacientes/{id}/informacion-medica/{r}/historial", ana, original).header("X-Medico-Id", carlos))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].version").value(1))
                .andExpect(jsonPath("$[0].vigente").value(false))
                .andExpect(jsonPath("$[0].medico").value("Laura Pérez"))
                .andExpect(jsonPath("$[1].version").value(2))
                .andExpect(jsonPath("$[1].medico").value("Carlos Pérez"))
                .andExpect(jsonPath("$[2].version").value(3))
                .andExpect(jsonPath("$[2].vigente").value(true))
                .andExpect(jsonPath("$[2].descripcion").value("Hipertensión controlada"))
                .andExpect(jsonPath("$[2].fechaRegistro").isNotEmpty());
        mvc.perform(get("/api/pacientes/{id}/informacion-medica/{r}/historial", ana, segunda).header("X-Medico-Id", carlos))
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void noSeActualizaUnaVersionQueYaFueReemplazada() throws Exception {
        Long original = registrar(ana, laura, "ALERGIA", "Penicilina");
        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", ana, original).header("X-Medico-Id", laura)
                .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Penicilina y amoxicilina\"}"))
                .andExpect(status().isOk());

        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", ana, original).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Otro cambio\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El registro ya fue reemplazado por una versión más reciente"));
        assertThat(registros.count()).isEqualTo(2);
    }

    @Test
    void unRegistroNoSePuedeLeerNiCambiarDesdeOtroPaciente() throws Exception {
        Long deAna = registrar(ana, laura, "ALERGIA", "Penicilina");

        mvc.perform(put("/api/pacientes/{id}/informacion-medica/{r}", luis, deAna).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Cambio\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Registro médico no encontrado"));
        mvc.perform(get("/api/pacientes/{id}/informacion-medica/{r}/historial", luis, deAna).header("X-Medico-Id", laura))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/pacientes/{id}/informacion-medica/999999", ana).header("X-Medico-Id", laura)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Cambio\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void laInformacionMedicaNoApareceEnLosDatosDelPaciente() throws Exception {
        registrar(ana, laura, "ALERGIA", "Penicilina");

        mvc.perform(get("/api/pacientes/{id}", ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").doesNotExist())
                .andExpect(jsonPath("$.alergias").doesNotExist())
                .andExpect(jsonPath("$.informacionMedica").doesNotExist());
    }
}
