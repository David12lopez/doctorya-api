package com.doctorya;

import com.doctorya.dtos.ConfirmacionCita;
import com.doctorya.entities.EstadoCita;
import com.doctorya.entities.Paciente;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IEstadoCitaRepository;
import com.doctorya.repositories.IHorarioAtencionRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import com.doctorya.services.IConfirmacionCitaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// HU01 + HU03 de punta a punta: se agenda una cita por la API y se comprueba que la confirmacion
// al paciente solo sale cuando la reserva quedo guardada. El servicio de confirmacion se simula.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:hu03_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ConfirmacionCitaIntegracionTests {

    @Autowired MockMvc mvc;
    @Autowired DatosDePrueba datos;
    @Autowired ICitaRepository citas;
    @Autowired IEstadoCitaRepository estados;
    @Autowired IPacienteRepository pacientes;
    @Autowired ITipoDocumentoRepository tipos;
    @Autowired IHorarioAtencionRepository horarios;
    @Autowired IMedicoEspecialidadRepository asignaciones;
    @Autowired IMedicoRepository medicos;
    @MockitoBean IConfirmacionCitaService confirmacion;

    Long medico;
    Integer paciente;
    LocalDate lunes = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);

    @BeforeEach
    void preparar() throws Exception {
        citas.deleteAll();
        horarios.deleteAll();
        asignaciones.deleteAll();
        medicos.deleteAll();
        pacientes.deleteAll();
        datos.catalogos();
        EstadoCita e = new EstadoCita();
        e.setId(1);
        e.setNombre("AGENDADA");
        estados.save(e);
        medico = datos.crearMedico("Laura", "1000001", "RM-CONF");
        Paciente p = new Paciente();
        p.setNombres("Ana");
        p.setApellidos("López");
        p.setTipoDocumento(tipos.findById(1).orElseThrow());
        p.setDocumento("12345678");
        p.setFechaNacimiento(LocalDate.of(1990, 1, 1));
        p.setTelefono("3001234567");
        p.setEmail("ana@example.com");
        paciente = pacientes.save(p).getId();
        mvc.perform(put("/api/medicos/{id}/especialidades", medico).contentType(MediaType.APPLICATION_JSON)
                .content("{\"especialidadIds\":[1]}")).andExpect(status().isOk());
        mvc.perform(post("/api/medicos/{id}/horarios", medico).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"diaSemana\":1,\"horaInicio\":\"08:00\",\"horaFin\":\"10:00\",\"duracionCitaMin\":30}"))
                .andExpect(status().isCreated());
    }

    String json(String fechaHora) {
        return "{\"pacienteId\":%d,\"medicoId\":%d,\"especialidadId\":1,\"fechaHoraInicio\":\"%s\"}"
                .formatted(paciente, medico, fechaHora);
    }

    @Test
    void agendarUnaCitaConfirmaAlPacienteConTodosSusDatos() throws Exception {
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes + "T08:00:00")))
                .andExpect(status().isCreated());

        ArgumentCaptor<ConfirmacionCita> captor = ArgumentCaptor.forClass(ConfirmacionCita.class);
        verify(confirmacion, times(1)).confirmar(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new ConfirmacionCita("Ana López", "ana@example.com",
                "3001234567", "Medicina general", "Laura Pérez", lunes.atTime(8, 0)));
    }

    @Test
    void unaReservaRechazadaNoGeneraConfirmacion() throws Exception {
        // Fecha pasada y hora fuera del bloque de atencion: se rechazan y no se confirma nada.
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                        .content(json(LocalDate.now().minusDays(1) + "T08:00:00")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes + "T07:00:00")))
                .andExpect(status().isBadRequest());
        verify(confirmacion, never()).confirmar(any());

        // La primera reserva valida se confirma una sola vez.
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes + "T08:00:00")))
                .andExpect(status().isCreated());
        verify(confirmacion, times(1)).confirmar(any());

        // Reservar el mismo horario otra vez da conflicto y no envia una segunda confirmacion.
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes + "T08:00:00")))
                .andExpect(status().isConflict());
        verify(confirmacion, times(1)).confirmar(any());
        assertThat(citas.count()).isEqualTo(1);
    }

    @Test
    void siLaConfirmacionFallaLaCitaQuedaAgendada() throws Exception {
        doThrow(new IllegalStateException("sin red")).when(confirmacion).confirmar(any());

        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes + "T08:00:00")))
                .andExpect(status().isCreated());

        assertThat(citas.count()).isEqualTo(1);
    }
}
