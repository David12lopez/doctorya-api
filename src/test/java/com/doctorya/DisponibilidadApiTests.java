package com.doctorya;

import com.doctorya.repositories.IHorarioAtencionRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.services.IDisponibilidadService;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de HU11: espacios disponibles y validacion de horarios habilitados.
@SpringBootTest
@AutoConfigureMockMvc
class DisponibilidadApiTests {

    @Autowired private MockMvc mvc;
    @Autowired private DatosDePrueba datos;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IHorarioAtencionRepository horarios;
    @Autowired private IMedicoEspecialidadRepository medicoEspecialidades;
    @Autowired private IDisponibilidadService disponibilidad;
    @MockitoBean private IOcupacionCitas ocupacionCitas;

    private Long laura;   // Medicina general, lunes 08:00-10:00 cada 30 min (4 espacios)
    private Long carlos;  // Medicina general, lunes 09:00-10:00 cada 60 min (1 espacio)
    private Long marta;   // Pediatria, sin horarios
    // Lunes de la proxima semana mas uno: siempre queda en el futuro.
    private final LocalDate lunes = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        datos.catalogos();
        laura = datos.crearMedico("Laura", "1000001", "RM-A");
        carlos = datos.crearMedico("Carlos", "1000002", "RM-B");
        marta = datos.crearMedico("Marta", "1000003", "RM-C");
        asignar(laura, "[1]");
        asignar(carlos, "[1]");
        asignar(marta, "[2]");
        bloque(laura, 1, "08:00", "10:00", 30);
        bloque(carlos, 1, "09:00", "10:00", 60);
    }

    @AfterEach
    void limpiar() {
        horarios.deleteAll();
        medicoEspecialidades.deleteAll();
        medicos.deleteAll();
    }

    private void asignar(Long medico, String ids) throws Exception {
        mvc.perform(put("/api/medicos/{id}/especialidades", medico)
                .contentType(MediaType.APPLICATION_JSON).content("{\"especialidadIds\":" + ids + "}"));
    }

    private void bloque(Long medico, int dia, String inicio, String fin, int duracion) throws Exception {
        mvc.perform(post("/api/medicos/{id}/horarios", medico).contentType(MediaType.APPLICATION_JSON)
                .content("{\"diaSemana\":%d,\"horaInicio\":\"%s\",\"horaFin\":\"%s\",\"duracionCitaMin\":%d}"
                        .formatted(dia, inicio, fin, duracion))).andExpect(status().isCreated());
    }

    private String rango(LocalDate desde, LocalDate hasta) {
        return "desde=" + desde + "&hasta=" + hasta;
    }

    @Test
    void listaLosEspaciosLibresDeLaEspecialidadOrdenadosPorHora() throws Exception {
        mvc.perform(get("/api/disponibilidad?especialidadId=1&" + rango(lunes, lunes.plusDays(6))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value(nullValue()))
                .andExpect(jsonPath("$.espacios", hasSize(5)))
                .andExpect(jsonPath("$.espacios[0].inicio").value(lunes + "T08:00:00"))
                .andExpect(jsonPath("$.espacios[0].fin").value(lunes + "T08:30:00"))
                .andExpect(jsonPath("$.espacios[0].medico").value("Laura Pérez"))
                .andExpect(jsonPath("$.espacios[0].especialidad").value("Medicina general"))
                .andExpect(jsonPath("$.espacios[2].inicio").value(lunes + "T09:00:00"))
                .andExpect(jsonPath("$.espacios[3].medico").value("Carlos Pérez"))
                .andExpect(jsonPath("$.espacios[3].fin").value(lunes + "T10:00:00"));
    }

    @Test
    void filtraPorMedicoYSinEspecialidadNoInformaLaEspecialidad() throws Exception {
        mvc.perform(get("/api/disponibilidad?medicoId=" + laura + "&" + rango(lunes, lunes)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.espacios", hasSize(4)))
                .andExpect(jsonPath("$.espacios[0].especialidadId").value(nullValue()))
                .andExpect(jsonPath("$.espacios[0].especialidad").value(nullValue()));
    }

    @Test
    void medicoYEspecialidadJuntosSoloSiElMedicoLaTiene() throws Exception {
        mvc.perform(get("/api/disponibilidad?especialidadId=1&medicoId=" + carlos + "&" + rango(lunes, lunes)))
                .andExpect(jsonPath("$.espacios", hasSize(1)));
        mvc.perform(get("/api/disponibilidad?especialidadId=2&medicoId=" + carlos + "&" + rango(lunes, lunes)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.espacios", hasSize(0)))
                .andExpect(jsonPath("$.mensaje").value("No hay horarios disponibles para los criterios seleccionados"));
    }

    @Test
    void sinEspaciosDevuelveUnMensajeInformativo() throws Exception {
        // La especialidad 2 solo tiene a Marta, que no configuro horarios.
        mvc.perform(get("/api/disponibilidad?especialidadId=2&" + rango(lunes, lunes.plusDays(6))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.espacios", hasSize(0)))
                .andExpect(jsonPath("$.mensaje").value("No hay horarios disponibles para los criterios seleccionados"));
        // Un martes no hay bloques de ningun medico.
        mvc.perform(get("/api/disponibilidad?especialidadId=1&" + rango(lunes.plusDays(1), lunes.plusDays(1))))
                .andExpect(jsonPath("$.espacios", hasSize(0)));
    }

    @Test
    void noOfreceEspaciosOcupadosPorUnaCitaActiva() throws Exception {
        when(ocupacionCitas.iniciosOcupados(eq(laura), any(), any()))
                .thenReturn(Set.of(lunes.atTime(8, 30), lunes.atTime(9, 0)));

        mvc.perform(get("/api/disponibilidad?medicoId=" + laura + "&" + rango(lunes, lunes)))
                .andExpect(jsonPath("$.espacios", hasSize(2)))
                .andExpect(jsonPath("$.espacios[0].inicio").value(lunes + "T08:00:00"))
                .andExpect(jsonPath("$.espacios[1].inicio").value(lunes + "T09:30:00"));
    }

    @Test
    void noOfreceEspaciosQueYaPasaron() throws Exception {
        LocalDate lunesPasado = LocalDate.now().with(TemporalAdjusters.previous(DayOfWeek.MONDAY));

        mvc.perform(get("/api/disponibilidad?medicoId=" + laura + "&" + rango(lunesPasado, lunesPasado)))
                .andExpect(jsonPath("$.espacios", hasSize(0)))
                .andExpect(jsonPath("$.mensaje").value(startsWith("No hay horarios")));
    }

    @Test
    void validaLosParametros() throws Exception {
        mvc.perform(get("/api/disponibilidad?" + rango(lunes, lunes)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Indique la especialidad o el médico"));
        mvc.perform(get("/api/disponibilidad?especialidadId=1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Las fechas desde y hasta son obligatorias"));
        mvc.perform(get("/api/disponibilidad?especialidadId=1&" + rango(lunes, lunes.minusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La fecha hasta no puede ser anterior a la fecha desde"));
        mvc.perform(get("/api/disponibilidad?especialidadId=1&" + rango(lunes, lunes.plusDays(31))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El rango de fechas no puede superar 31 días"));
        mvc.perform(get("/api/disponibilidad?especialidadId=1&" + rango(lunes, lunes.plusDays(30))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/disponibilidad?especialidadId=1&desde=ayer&hasta=" + lunes))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos inválidos"));
        mvc.perform(get("/api/disponibilidad?especialidadId=99&" + rango(lunes, lunes)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Especialidad no encontrada"));
        mvc.perform(get("/api/disponibilidad?medicoId=999999&" + rango(lunes, lunes)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
    }

    @Test
    void reconoceLosHorariosHabilitadosParaAgendar() {
        // Lunes 08:00-10:00 cada 30 minutos.
        assertThat(disponibilidad.esHorarioHabilitado(laura, 1, lunes.atTime(8, 0))).isTrue();
        assertThat(disponibilidad.esHorarioHabilitado(laura, 1, lunes.atTime(9, 30))).isTrue();
        assertThat(disponibilidad.esHorarioHabilitado(laura, 1, lunes.atTime(7, 30))).isFalse();
        assertThat(disponibilidad.esHorarioHabilitado(laura, 1, lunes.atTime(8, 45))).isFalse();
        assertThat(disponibilidad.esHorarioHabilitado(laura, 1, lunes.atTime(10, 0))).isFalse();
        assertThat(disponibilidad.esHorarioHabilitado(laura, 1, lunes.plusDays(1).atTime(8, 0))).isFalse();
        // El medico no tiene esa especialidad.
        assertThat(disponibilidad.esHorarioHabilitado(laura, 2, lunes.atTime(8, 0))).isFalse();
        // Cita de una hora: solo cabe una a las 09:00.
        assertThat(disponibilidad.esHorarioHabilitado(carlos, 1, lunes.atTime(9, 0))).isTrue();
        assertThat(disponibilidad.esHorarioHabilitado(carlos, 1, lunes.atTime(9, 30))).isFalse();
    }

    @Test
    void entregaLaDuracionDelEspacioParaGuardarlaEnLaCita() {
        assertThat(disponibilidad.duracionDelEspacio(laura, lunes.atTime(8, 30))).contains(30);
        assertThat(disponibilidad.duracionDelEspacio(carlos, lunes.atTime(9, 0))).contains(60);
        assertThat(disponibilidad.duracionDelEspacio(carlos, LocalDateTime.of(lunes, java.time.LocalTime.of(11, 0)))).isEmpty();
    }
}
