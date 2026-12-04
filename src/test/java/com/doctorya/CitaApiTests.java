package com.doctorya;

import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.entities.*;
import com.doctorya.repositories.*;
import com.doctorya.services.ICitaService;
import com.doctorya.services.CitaAgendada;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import com.doctorya.exception.ApiExceptionHandler;
import com.doctorya.exception.NegocioException;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:hu01_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@RecordApplicationEvents
class CitaApiTests {
    @Autowired MockMvc mvc;
    @Autowired DatosDePrueba datos;
    @Autowired ICitaRepository citas;
    @Autowired IEstadoCitaRepository estados;
    @Autowired IPacienteRepository pacientes;
    @Autowired ITipoDocumentoRepository tipos;
    @Autowired IHorarioAtencionRepository horarios;
    @Autowired IMedicoEspecialidadRepository asignaciones;
    @Autowired IMedicoRepository medicos;
    @Autowired ICitaService servicio;
    @Autowired ApplicationEvents eventos;
    Long medico;
    Integer paciente;
    Long bloque;
    LocalDate lunes=LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);

    @BeforeEach
    void preparar() throws Exception {
        citas.deleteAll(); horarios.deleteAll(); asignaciones.deleteAll();
        medicos.deleteAll(); pacientes.deleteAll();
        datos.catalogos();
        EstadoCita e=new EstadoCita(); e.setId(1); e.setNombre("AGENDADA"); estados.save(e);
        medico=datos.crearMedico("Laura","1000001","RM-CITAS");
        Paciente p=new Paciente(); p.setNombres("Ana"); p.setApellidos("López");
        p.setTipoDocumento(tipos.findById(1).orElseThrow()); p.setDocumento("12345678");
        p.setFechaNacimiento(LocalDate.of(1990,1,1)); p.setTelefono("3001234567"); p.setEmail("ana@example.com");
        paciente=pacientes.save(p).getId();
        mvc.perform(put("/api/medicos/{id}/especialidades",medico).contentType(MediaType.APPLICATION_JSON)
                .content("""
{"especialidadIds":[1]}
""")).andExpect(status().isOk());
        mvc.perform(post("/api/medicos/{id}/horarios",medico).contentType(MediaType.APPLICATION_JSON)
                .content("""
{"diaSemana":1,"horaInicio":"08:00","horaFin":"10:00","duracionCitaMin":30}
"""))
                .andExpect(status().isCreated());
        bloque=horarios.findByMedico_IdAndDiaSemana(medico,1).getFirst().getId();
    }

    CrearCitaRequest solicitud(LocalDateTime inicio) {
        CrearCitaRequest r=new CrearCitaRequest(); r.setPacienteId(paciente); r.setMedicoId(medico);
        r.setEspecialidadId(1); r.setFechaHoraInicio(inicio); return r;
    }
    String json(String fecha) {
        return """
{"pacienteId":%d,"medicoId":%d,"especialidadId":1,"fechaHoraInicio":"%s"}
"""
                .formatted(paciente,medico,fecha);
    }

    @Test void creaConsultaYDescuentaDisponibilidad() throws Exception {
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes+"T08:00:00")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.mensaje").value("Cita agendada"))
                .andExpect(jsonPath("$.citaId").isNumber());
        Long id=citas.findAll().getFirst().getCitaId();
        mvc.perform(get("/api/citas/{id}",id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.paciente").value("Ana López"))
                .andExpect(jsonPath("$.medico").value("Laura Pérez"))
                .andExpect(jsonPath("$.especialidad").value("Medicina general"))
                .andExpect(jsonPath("$.estado").value("AGENDADA")).andExpect(jsonPath("$.duracionMin").value(30))
                .andExpect(jsonPath("$.fechaHoraFin").value(lunes+"T08:30:00"));
        mvc.perform(get("/api/disponibilidad").param("medicoId",medico.toString())
                .param("desde",lunes.toString()).param("hasta",lunes.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.espacios",hasSize(3)))
                .andExpect(jsonPath("$.espacios[0].inicio").value(lunes+"T08:30:00"));
        assertThat(eventos.stream(CitaAgendada.class).count()).isEqualTo(1);
    }

    @Test void rechazaDuplicadaSinOtraNotificacion() throws Exception {
        servicio.crearCita(solicitud(lunes.atTime(8,0)));
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes+"T08:00:00")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.mensaje")
                        .value("Horario no disponible, seleccione otro"));
        assertThat(citas.count()).isEqualTo(1);
        assertThat(eventos.stream(CitaAgendada.class).count()).isEqualTo(1);
    }

    @Test void dosSolicitudesSimultaneasSoloReservanUnaCita() throws Exception {
        var inicio=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            Callable<Integer> reservar=() -> {
                inicio.await();
                try { servicio.crearCita(solicitud(lunes.atTime(8,0))); return 201; }
                catch(NegocioException e) { return codigoHttp(e); }
            };
            var a=pool.submit(reservar); var b=pool.submit(reservar); inicio.countDown();
            assertThat(java.util.List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201,409);
        }
        assertThat(citas.count()).isEqualTo(1);
    }

    @Test void rechazaFueraDelBloqueYFueraDeLaGrilla() throws Exception {
        for(String hora:java.util.List.of("07:00:00","08:15:00","10:00:00"))
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes+"T"+hora)))
                    .andExpect(status().isBadRequest());
        assertThat(citas.count()).isZero();
    }
    @Test void rechazaFechasInvalidasSinGuardarNiNotificar() throws Exception {
        for (String fecha : java.util.List.of("", " ", "078-12-15T09:00:00",
                "0078-12-15T09:00:00", "10000-12-15T09:00:00", "+10000-12-15T09:00:00",
                "2027-02-29T09:00:00", "2027-13-01T09:00:00", "2027-04-31T09:00:00",
                "2027-12-15T24:00:00", "2027-12-15T09:60:00", "2027-12-15T09:00:60",
                "15/12/2027 09:00", "2027-12-15", "2027-12-15T09:00",
                "2027-12-15T09:00:00Z", LocalDate.now().minusDays(1) + "T09:00:00")) {
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(fecha)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje").value("Fecha inválida"));
        }
        for (String valor : java.util.List.of("null", "123", "true", "{}", "[]", "[2027,12,15,9,0]")) {
            String cuerpo = """
                    {"pacienteId":%d,"medicoId":%d,"especialidadId":1,"fechaHoraInicio":%s}
                    """.formatted(paciente, medico, valor);
            mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje").value("Fecha inválida"));
        }
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("""
                {"pacienteId":%d,"medicoId":%d,"especialidadId":1}
                """.formatted(paciente, medico)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Fecha inválida"));
        assertThat(citas.count()).isZero();
        assertThat(eventos.stream(CitaAgendada.class).count()).isZero();
    }
    @Test void rechazaFechaPasada() throws Exception {
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                .content(json(LocalDate.now().minusDays(1)+"T08:00:00"))).andExpect(status().isBadRequest());
    }
    @Test void rechazaPacienteInactivo() throws Exception {
        var p=pacientes.findById(paciente).orElseThrow(); p.setActivo(false); pacientes.save(p);
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json(lunes+"T08:00:00")))
                .andExpect(status().isNotFound());
    }
    @Test void rechazaEspecialidadNoAsignada() {
        var r=solicitud(lunes.atTime(8,0)); r.setEspecialidadId(2);
        assertThatThrownBy(() -> servicio.crearCita(r)).isInstanceOfSatisfying(NegocioException.class,
                e -> assertThat(codigoHttp(e)).isEqualTo(400));
    }
    @Test void rechazaCamposFaltantesYConsultaInexistente() throws Exception {
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("""
{}
"""))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/citas/999999")).andExpect(status().isNotFound());
    }
    @Test void protegeElBloqueConCitasFuturas() throws Exception {
        servicio.crearCita(solicitud(lunes.atTime(8,0)));
        mvc.perform(delete("/api/medicos/{id}/horarios/{bloque}",medico,bloque)).andExpect(status().isConflict());
        mvc.perform(put("/api/medicos/{id}/horarios/{bloque}",medico,bloque)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
{"diaSemana":1,"horaInicio":"08:00","horaFin":"10:00","duracionCitaMin":60}
"""))
                .andExpect(status().isConflict());
        assertThat(citas.findAll().getFirst().getDuracionMin()).isEqualTo(30);
    }
    @Test void bajaDelPacienteConservaLaCita() throws Exception {
        Long id=servicio.crearCita(solicitud(lunes.atTime(8,0))).citaId();
        mvc.perform(delete("/api/pacientes/{id}",paciente)).andExpect(status().isNoContent());
        mvc.perform(get("/api/citas/{id}",id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.pacienteId").value(paciente));
    }

    @Autowired com.doctorya.services.IMedicoService servicioMedicos;

    @Test void bloqueaLaBajaPorEstadoAgendadaInclusoSiLaFechaPaso() throws Exception {
        Long citaId = servicio.crearCita(solicitud(lunes.atTime(8,0))).citaId();
        var cita = citas.findById(citaId).orElseThrow();
        cita.setFechaHoraInicio(LocalDateTime.now().minusDays(1));
        citas.saveAndFlush(cita);
        mvc.perform(delete("/api/medicos/{id}", medico)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("No es posible eliminar el médico porque tiene una cita agendada."));
        assertThat(medicos.findById(medico).orElseThrow().isActivo()).isTrue();
        assertThat(citas.count()).isEqualTo(1);
    }

    @Test void otroEstadoPermiteBajaYConservaHistoricoAlReactivar() throws Exception {
        Long citaId = servicio.crearCita(solicitud(lunes.atTime(8,0))).citaId();
        // Estado solo de prueba: no agrega estados al catálogo de producción.
        EstadoCita otro = new EstadoCita(); otro.setId(99); otro.setNombre("OTRO_ESTADO_PRUEBA");
        estados.save(otro);
        var cita = citas.findById(citaId).orElseThrow();
        cita.setEstado(otro);
        citas.saveAndFlush(cita);
        mvc.perform(delete("/api/medicos/{id}", medico)).andExpect(status().isOk());
        assertThat(medicos.findById(medico).orElseThrow().isActivo()).isFalse();
        mvc.perform(get("/api/citas/{id}", citaId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.medicoId").value(medico))
                .andExpect(jsonPath("$.medico").value("Laura Pérez"));
        mvc.perform(post("/api/medicos/{id}/reactivacion", medico)).andExpect(status().isOk());
        mvc.perform(get("/api/citas/{id}", citaId)).andExpect(status().isOk());
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                .content(json(lunes+"T08:30:00"))).andExpect(status().isCreated());
        assertThat(citas.count()).isEqualTo(2);
    }

    @Test void inactivoNoReservaNiOfreceEspaciosYReactivadoSi() throws Exception {
        mvc.perform(delete("/api/medicos/{id}", medico)).andExpect(status().isOk());
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                .content(json(lunes+"T08:00:00"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No es posible agendar una cita con un médico inactivo"));
        assertThat(citas.count()).isZero();
        assertThat(eventos.stream(CitaAgendada.class).count()).isZero();
        mvc.perform(get("/api/disponibilidad").param("medicoId",medico.toString())
                .param("desde",lunes.toString()).param("hasta",lunes.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.espacios",hasSize(0)));
        mvc.perform(get("/api/especialidades/1/medicos")).andExpect(status().isOk())
                .andExpect(jsonPath("$",hasSize(0)));
        mvc.perform(post("/api/medicos/{id}/reactivacion", medico)).andExpect(status().isOk());
        mvc.perform(get("/api/disponibilidad").param("medicoId",medico.toString())
                .param("desde",lunes.toString()).param("hasta",lunes.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.espacios",hasSize(4)));
        mvc.perform(get("/api/especialidades/1/medicos")).andExpect(status().isOk())
                .andExpect(jsonPath("$",hasSize(1)));
        mvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                .content(json(lunes+"T08:00:00"))).andExpect(status().isCreated());
    }

    @Test void reservaYBajaSimultaneasNoDejanCitaAgendadaConMedicoInactivo() throws Exception {
        var inicio = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var reserva = pool.submit(() -> {
                inicio.await();
                try { servicio.crearCita(solicitud(lunes.atTime(8,0))); return 201; }
                catch (NegocioException e) { return codigoHttp(e); }
            });
            var baja = pool.submit(() -> {
                inicio.await();
                try { servicioMedicos.eliminar(medico); return 200; }
                catch (NegocioException e) { return codigoHttp(e); }
            });
            inicio.countDown();
            int resultadoReserva = reserva.get(20,TimeUnit.SECONDS);
            int resultadoBaja = baja.get(20,TimeUnit.SECONDS);
            assertThat(java.util.List.of(resultadoReserva,resultadoBaja))
                    .isIn(java.util.List.of(201,409), java.util.List.of(409,200));
        }
        assertThat(citas.count()).isEqualTo(medicos.findById(medico).orElseThrow().isActivo() ? 1 : 0);
    }

    // Codigo HTTP que el manejador de errores asigna a un error de negocio.
    private static int codigoHttp(NegocioException e) {
        return new ApiExceptionHandler().manejarNegocio(e).getStatusCode().value();
    }
}
