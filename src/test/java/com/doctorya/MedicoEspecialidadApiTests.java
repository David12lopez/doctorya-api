package com.doctorya;

import com.doctorya.repositories.IHorarioAtencionRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de HU11: especialidades de cada medico.
@SpringBootTest
@AutoConfigureMockMvc
class MedicoEspecialidadApiTests {

    @Autowired private MockMvc mvc;
    @Autowired private DatosDePrueba datos;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IMedicoEspecialidadRepository medicoEspecialidades;
    @Autowired private IHorarioAtencionRepository horarios;

    private Long laura;
    private Long carlos;

    @BeforeEach
    void preparar() {
        limpiar();
        datos.catalogos();
        laura = datos.crearMedico("Laura", "1000001", "RM-A");
        carlos = datos.crearMedico("Carlos", "1000002", "RM-B");
    }

    // Se limpia tambien al final para no dejar datos que bloqueen las otras pruebas.
    @AfterEach
    void limpiar() {
        horarios.deleteAll();
        medicoEspecialidades.deleteAll();
        medicos.deleteAll();
    }

    private void asignar(Long medicoId, String ids) throws Exception {
        mvc.perform(put("/api/medicos/{id}/especialidades", medicoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidadIds\":" + ids + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void asignaVariasEspecialidadesYLasConsulta() throws Exception {
        mvc.perform(put("/api/medicos/{id}/especialidades", laura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidadIds\":[1,2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Especialidades asignadas correctamente"))
                .andExpect(jsonPath("$.especialidades", hasSize(2)))
                .andExpect(jsonPath("$.especialidades[0].nombre").value("Medicina general"))
                .andExpect(jsonPath("$.especialidades[1].nombre").value("Pediatría"));

        mvc.perform(get("/api/medicos/{id}/especialidades", laura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void asignarReemplazaLasEspecialidadesAnteriores() throws Exception {
        asignar(laura, "[1,2]");
        asignar(laura, "[2]");

        mvc.perform(get("/api/medicos/{id}/especialidades", laura))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(2));
    }

    @Test
    void asignarDosVecesLoMismoNoDuplica() throws Exception {
        asignar(laura, "[1]");
        asignar(laura, "[1,1]");

        assertThat(medicoEspecialidades.count()).isEqualTo(1);
    }

    @Test
    void especialidadInexistenteDevuelve400() throws Exception {
        mvc.perform(put("/api/medicos/{id}/especialidades", laura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"especialidadIds\":[1,99]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Alguna especialidad no es válida"));
        assertThat(medicoEspecialidades.count()).isZero();
    }

    @Test
    void listaVaciaOAusenteDevuelve400() throws Exception {
        mvc.perform(put("/api/medicos/{id}/especialidades", laura)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"especialidadIds\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Debe indicar al menos una especialidad"));
        mvc.perform(put("/api/medicos/{id}/especialidades", laura)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void medicoInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/medicos/999999/especialidades"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
        mvc.perform(put("/api/medicos/999999/especialidades")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"especialidadIds\":[1]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void consultaLosMedicosDeUnaEspecialidad() throws Exception {
        asignar(laura, "[1,2]");
        asignar(carlos, "[1]");

        mvc.perform(get("/api/especialidades/1/medicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nombres").value("Laura"))
                .andExpect(jsonPath("$[1].nombres").value("Carlos"));
        mvc.perform(get("/api/especialidades/2/medicos"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombres").value("Laura"));
    }

    @Test
    void especialidadSinMedicosDevuelveListaVaciaYInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/especialidades/1/medicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/especialidades/99/medicos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Especialidad no encontrada"));
    }

    @Test
    void alEliminarAlMedicoSeEliminanSusEspecialidades() throws Exception {
        asignar(laura, "[1,2]");

        medicos.deleteById(laura);

        assertThat(medicoEspecialidades.count()).isZero();
    }
}
