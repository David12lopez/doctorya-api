package com.doctorya;

import com.doctorya.repositories.IHorarioAtencionRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.services.IOcupacionCitas;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de HU11: horarios de atencion de cada medico.
@SpringBootTest
@AutoConfigureMockMvc
class HorarioAtencionApiTests {

    @Autowired private MockMvc mvc;
    @Autowired private DatosDePrueba datos;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IHorarioAtencionRepository horarios;
    @Autowired private IMedicoEspecialidadRepository medicoEspecialidades;
    @MockitoBean private IOcupacionCitas ocupacionCitas;

    private Long laura;
    private Long carlos;

    @BeforeEach
    void preparar() {
        limpiar();
        datos.catalogos();
        laura = datos.crearMedico("Laura", "1000001", "RM-A");
        carlos = datos.crearMedico("Carlos", "1000002", "RM-B");
    }

    @AfterEach
    void limpiar() {
        horarios.deleteAll();
        medicoEspecialidades.deleteAll();
        medicos.deleteAll();
    }

    private String bloque(int dia, String inicio, String fin, Integer duracion) {
        return "{\"diaSemana\":%d,\"horaInicio\":\"%s\",\"horaFin\":\"%s\"%s}".formatted(
                dia, inicio, fin, duracion == null ? "" : ",\"duracionCitaMin\":" + duracion);
    }

    private Long crear(Long medicoId, String json) throws Exception {
        MvcResult r = mvc.perform(post("/api/medicos/{id}/horarios", medicoId)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(r.getResponse().getContentAsString());
        assertThat(m.find()).isTrue();
        return Long.valueOf(m.group(1));
    }

    private void esperarConflicto(Long medicoId, String json, String mensaje, int estado) throws Exception {
        mvc.perform(post("/api/medicos/{id}/horarios", medicoId)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(estado))
                .andExpect(jsonPath("$.mensaje", org.hamcrest.Matchers.containsString(mensaje)));
    }

    @Test
    void creaUnBloqueConDuracionPorDefectoDe30Minutos() throws Exception {
        mvc.perform(post("/api/medicos/{id}/horarios", laura)
                        .contentType(MediaType.APPLICATION_JSON).content(bloque(1, "08:00", "12:00", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Horario de atención creado correctamente"))
                .andExpect(jsonPath("$.horario.medicoId").value(laura))
                .andExpect(jsonPath("$.horario.diaSemana").value(1))
                .andExpect(jsonPath("$.horario.horaInicio").value("08:00:00"))
                .andExpect(jsonPath("$.horario.horaFin").value("12:00:00"))
                .andExpect(jsonPath("$.horario.duracionCitaMin").value(30));
    }

    @Test
    void permiteVariosBloquesElMismoDiaYBloquesContiguos() throws Exception {
        crear(laura, bloque(1, "08:00", "12:00", 30));
        crear(laura, bloque(1, "12:00", "14:00", 30));
        crear(laura, bloque(1, "15:00", "18:00", 60));
        crear(laura, bloque(3, "08:00", "12:00", 30));

        mvc.perform(get("/api/medicos/{id}/horarios", laura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].horaInicio").value("08:00:00"))
                .andExpect(jsonPath("$[2].horaInicio").value("15:00:00"))
                .andExpect(jsonPath("$[3].diaSemana").value(3));
    }

    @Test
    void rechazaBloquesQueSeCruzanConOtroDelMismoMedicoYDia() throws Exception {
        crear(laura, bloque(1, "08:00", "12:00", 30));

        esperarConflicto(laura, bloque(1, "11:00", "13:00", 30),
                "se cruza con otro bloque", 409);
        esperarConflicto(laura, bloque(1, "07:00", "09:00", 30), "se cruza", 409);
        esperarConflicto(laura, bloque(1, "09:00", "10:00", 30), "se cruza", 409);
        // Otro dia u otro medico no se cruzan.
        crear(laura, bloque(2, "08:00", "12:00", 30));
        crear(carlos, bloque(1, "08:00", "12:00", 30));
    }

    @Test
    void validaLasHorasYLaDuracion() throws Exception {
        esperarConflicto(laura, bloque(1, "12:00", "08:00", 30),
                "La hora de fin debe ser mayor que la hora de inicio", 400);
        esperarConflicto(laura, bloque(1, "08:00", "08:00", 30),
                "La hora de fin debe ser mayor que la hora de inicio", 400);
        esperarConflicto(laura, bloque(1, "08:00", "08:45", 30), "múltiplo exacto", 400);
        esperarConflicto(laura, bloque(1, "08:00", "09:00", 4), "entre 5 y 240", 400);
        esperarConflicto(laura, bloque(1, "08:00", "09:00", 241), "entre 5 y 240", 400);
        esperarConflicto(laura, bloque(0, "08:00", "09:00", 30), "entre 1 (lunes) y 7 (domingo)", 400);
        esperarConflicto(laura, bloque(8, "08:00", "09:00", 30), "entre 1 (lunes) y 7 (domingo)", 400);
        esperarConflicto(laura, "{}", "obligatori", 400);
        assertThat(horarios.count()).isZero();
    }

    @Test
    void medicoInexistenteDevuelve404() throws Exception {
        esperarConflicto(999999L, bloque(1, "08:00", "09:00", 30), "Médico no encontrado", 404);
        mvc.perform(get("/api/medicos/999999/horarios")).andExpect(status().isNotFound());
    }

    @Test
    void actualizaUnBloqueSinCruzarseConsigoMismo() throws Exception {
        Long id = crear(laura, bloque(1, "08:00", "12:00", 30));
        crear(laura, bloque(1, "14:00", "18:00", 30));

        mvc.perform(put("/api/medicos/{m}/horarios/{h}", laura, id)
                        .contentType(MediaType.APPLICATION_JSON).content(bloque(1, "09:00", "13:00", 60)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Horario de atención actualizado correctamente"))
                .andExpect(jsonPath("$.horario.horaInicio").value("09:00:00"))
                .andExpect(jsonPath("$.horario.duracionCitaMin").value(60));
        mvc.perform(put("/api/medicos/{m}/horarios/{h}", laura, id)
                        .contentType(MediaType.APPLICATION_JSON).content(bloque(1, "09:00", "15:00", 60)))
                .andExpect(status().isConflict());
    }

    @Test
    void noModificaNiEliminaUnBloqueConCitasFuturasActivas() throws Exception {
        Long id = crear(laura, bloque(1, "08:00", "12:00", 30));
        when(ocupacionCitas.hayCitasFuturasEnBloque(anyLong(), anyInt(), any(), any(), any())).thenReturn(true);

        mvc.perform(put("/api/medicos/{m}/horarios/{h}", laura, id)
                        .contentType(MediaType.APPLICATION_JSON).content(bloque(1, "09:00", "12:00", 30)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No es posible modificar el horario porque tiene citas futuras activas"));
        mvc.perform(delete("/api/medicos/{m}/horarios/{h}", laura, id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No es posible eliminar el horario porque tiene citas futuras activas"));
        assertThat(horarios.count()).isEqualTo(1);
    }

    @Test
    void eliminaUnBloqueYLuegoDevuelve404() throws Exception {
        Long id = crear(laura, bloque(1, "08:00", "12:00", 30));

        mvc.perform(delete("/api/medicos/{m}/horarios/{h}", laura, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Horario de atención eliminado correctamente"));
        mvc.perform(delete("/api/medicos/{m}/horarios/{h}", laura, id)).andExpect(status().isNotFound());
    }

    @Test
    void unMedicoNoPuedeTocarElHorarioDeOtro() throws Exception {
        Long id = crear(laura, bloque(1, "08:00", "12:00", 30));

        mvc.perform(put("/api/medicos/{m}/horarios/{h}", carlos, id)
                        .contentType(MediaType.APPLICATION_JSON).content(bloque(1, "09:00", "12:00", 30)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Horario no encontrado"));
        mvc.perform(delete("/api/medicos/{m}/horarios/{h}", carlos, id)).andExpect(status().isNotFound());
    }

    @Test
    void alEliminarAlMedicoSeEliminanSusHorarios() throws Exception {
        crear(laura, bloque(1, "08:00", "12:00", 30));
        crear(laura, bloque(2, "08:00", "12:00", 30));

        medicos.deleteById(laura);

        assertThat(horarios.count()).isZero();
    }
}
