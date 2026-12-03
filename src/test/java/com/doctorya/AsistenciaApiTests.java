package com.doctorya;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.doctorya.entities.Cita;
import com.doctorya.entities.EstadoCita;
import com.doctorya.entities.Medico;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.acceso.AccesoMedico;
import com.doctorya.entities.acceso.Permiso;
import com.doctorya.entities.acceso.Rol;
import com.doctorya.repositories.acceso.IAccesoMedicoRepository;
import com.doctorya.repositories.acceso.IPermisoRepository;
import com.doctorya.repositories.acceso.IRolRepository;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IEstadoCitaRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import com.doctorya.repositories.asistencia.IAsistenciaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

// HU05 - Registrar asistencia de pacientes a citas medicas.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:hu05_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AsistenciaApiTests {

    private static final String ENCABEZADO = "X-Medico-Id";

    @Autowired private MockMvc mvc;
    @Autowired private DatosDePrueba datos;
    @Autowired private IAsistenciaRepository asistencias;
    @Autowired private ICitaRepository citas;
    @Autowired private IEstadoCitaRepository estados;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IPacienteRepository pacientes;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IEspecialidadRepository especialidades;
    @Autowired private IAccesoMedicoRepository accesos;
    @Autowired private IRolRepository roles;
    @Autowired private IPermisoRepository permisos;

    private Medico medico;
    private Medico otroMedico;
    private Medico administrador;
    private Paciente paciente;
    private EstadoCita agendada;
    private EstadoCita cancelada;

    @BeforeEach
    void preparar() {
        asistencias.deleteAll();
        accesos.deleteAll();
        roles.deleteAll();
        permisos.deleteAll();
        citas.deleteAll();
        medicos.deleteAll();
        pacientes.deleteAll();
        datos.catalogos();
        agendada = estado(1, "AGENDADA");
        cancelada = estado(2, "CANCELADA");
        estado(3, "ASISTIDA");
        estado(4, "NO_ASISTIO");
        medico = medicos.findById(datos.crearMedico("Laura", "1000001", "RM-HU05A")).orElseThrow();
        otroMedico = medicos.findById(datos.crearMedico("Carlos", "1000002", "RM-HU05B")).orElseThrow();
        administrador = medicos.findById(datos.crearMedico("Admin", "1000003", "RM-HU05C")).orElseThrow();
        prepararAccesos();

        Paciente p = new Paciente();
        p.setNombres("Ana");
        p.setApellidos("López");
        p.setTipoDocumento(tipos.findById(1).orElseThrow());
        p.setDocumento("12345678");
        p.setFechaNacimiento(LocalDate.of(1990, 1, 1));
        p.setTelefono("3001234567");
        p.setEmail("ana@correo.com");
        paciente = pacientes.save(p);
    }

    // Roles de HU12 que usa la consulta del historial: MEDICO (AGENDA_VER), ADMINISTRADOR (ademas MEDICO_ADMINISTRAR)
    // y un rol sin permisos.
    private void prepararAccesos() {
        Permiso verAgenda = permiso(7, "AGENDA_VER");
        Permiso administrar = permiso(1, "MEDICO_ADMINISTRAR");
        rol(1, "ADMINISTRADOR", verAgenda, administrar);
        rol(2, "MEDICO", verAgenda);
        rol(3, "SIN_PERMISOS");
        darAcceso(medico.getId(), 2, true);
        darAcceso(otroMedico.getId(), 2, true);
        darAcceso(administrador.getId(), 1, true);
    }

    private Permiso permiso(int id, String codigo) {
        Permiso p = new Permiso();
        p.setId(id);
        p.setCodigo(codigo);
        p.setDescripcion(codigo);
        return permisos.save(p);
    }

    private void rol(int id, String nombre, Permiso... delRol) {
        Rol r = new Rol();
        r.setId(id);
        r.setNombre(nombre);
        r.setDescripcion(nombre);
        r.getPermisos().addAll(java.util.Arrays.asList(delRol));
        roles.save(r);
    }

    private void darAcceso(Long medicoId, int rolId, boolean activo) {
        AccesoMedico a = new AccesoMedico();
        a.setMedicoId(medicoId);
        a.setRol(roles.findById(rolId).orElseThrow());
        a.setActivo(activo);
        accesos.save(a);
    }

    // Toda consulta de la clase lleva por defecto el encabezado del medico solicitante.
    private MockHttpServletRequestBuilder get(String url) {
        return MockMvcRequestBuilders.get(url).header(ENCABEZADO, medico.getId());
    }

    private EstadoCita estado(int id, String nombre) {
        EstadoCita e = new EstadoCita();
        e.setId(id);
        e.setNombre(nombre);
        return estados.save(e);
    }

    private Long cita(Medico delMedico, LocalDateTime inicio, EstadoCita estado) {
        Cita c = new Cita();
        c.setPaciente(paciente);
        c.setMedico(delMedico);
        c.setEspecialidad(especialidades.findById(DatosDePrueba.MEDICINA_GENERAL).orElseThrow());
        c.setFechaHoraInicio(inicio.truncatedTo(ChronoUnit.MINUTES));
        c.setDuracionMin(30);
        c.setEstado(estado);
        c.setSlotOcupado(estado == cancelada ? null : 1);
        return citas.save(c).getCitaId();
    }

    // Cita agendada que empezo hace una hora: ya se puede registrar su asistencia.
    private Long citaYaIniciada() {
        return cita(medico, LocalDateTime.now().minusHours(1), agendada);
    }

    private ResultActions registrar(Long citaId, Long medicoId, String cuerpo) throws Exception {
        var peticion = post("/api/citas/" + citaId + "/asistencia")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        if (medicoId != null) {
            peticion.header(ENCABEZADO, medicoId);
        }
        return mvc.perform(peticion);
    }

    private static String resultado(String valor) {
        return "{\"resultado\":\"" + valor + "\"}";
    }

    // ---------- Criterio 2: lista de pacientes con citas del dia ----------

    @Test
    void listaLasCitasDelDiaDelMedicoOrdenadasYSinCanceladas() throws Exception {
        LocalDate dia = LocalDate.now().minusDays(1);
        Long tarde = cita(medico, dia.atTime(15, 0), agendada);
        Long manana = cita(medico, dia.atTime(9, 0), agendada);
        cita(medico, dia.atTime(11, 0), cancelada);
        cita(otroMedico, dia.atTime(10, 0), agendada);
        cita(medico, dia.plusDays(1).atTime(9, 0), agendada);

        mvc.perform(get("/api/medicos/" + medico.getId() + "/citas-del-dia?fecha=" + dia))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].citaId").value(manana))
                .andExpect(jsonPath("$[1].citaId").value(tarde))
                .andExpect(jsonPath("$[0].paciente").value("Ana López"))
                .andExpect(jsonPath("$[0].especialidad").value("Medicina general"))
                .andExpect(jsonPath("$[0].estadoCita").value("AGENDADA"))
                .andExpect(jsonPath("$[0].asistencia").value(nullValue()));
    }

    @Test
    void sinFechaListaLasCitasDeHoy() throws Exception {
        LocalDate hoy = LocalDate.now();
        cita(medico, hoy.atTime(12, 0), agendada);
        cita(medico, hoy.plusDays(1).atTime(12, 0), agendada);

        mvc.perform(get("/api/medicos/" + medico.getId() + "/citas-del-dia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void laListaDelDiaMuestraLaAsistenciaYaRegistrada() throws Exception {
        LocalDate ayer = LocalDate.now().minusDays(1);
        Long id = cita(medico, ayer.atTime(9, 0), agendada);
        registrar(id, medico.getId(), resultado("ASISTIO")).andExpect(status().isCreated());

        mvc.perform(get("/api/medicos/" + medico.getId() + "/citas-del-dia?fecha=" + ayer))
                .andExpect(jsonPath("$[0].estadoCita").value("ASISTIDA"))
                .andExpect(jsonPath("$[0].asistencia").value("ASISTIO"));
    }

    // ---------- Criterios 1, 3, 4, 5 y 6: registrar y actualizar el estado ----------

    @Test
    void marcaLaCitaComoAsistidaYActualizaSuEstado() throws Exception {
        Long id = citaYaIniciada();

        registrar(id, medico.getId(), "{\"resultado\":\"ASISTIO\",\"observacion\":\"  Llegó puntual  \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Asistencia registrada"))
                .andExpect(jsonPath("$.citaId").value(id))
                .andExpect(jsonPath("$.resultado").value("ASISTIO"))
                .andExpect(jsonPath("$.estadoCita").value("ASISTIDA"));

        assertThat(citas.findById(id).orElseThrow().getEstado().getNombre()).isEqualTo("ASISTIDA");
        var registro = asistencias.findAll().getFirst();
        assertThat(registro.getCita().getCitaId()).isEqualTo(id);
        assertThat(registro.getRegistradoPor().getId()).isEqualTo(medico.getId());
        assertThat(registro.getFechaRegistro()).isNotNull();
        assertThat(registro.getObservacion()).isEqualTo("Llegó puntual");
    }

    @Test
    void registraLaInasistenciaYActualizaElEstado() throws Exception {
        Long id = citaYaIniciada();

        registrar(id, medico.getId(), resultado("NO_ASISTIO"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Inasistencia registrada"))
                .andExpect(jsonPath("$.estadoCita").value("NO_ASISTIO"));

        assertThat(citas.findById(id).orElseThrow().getEstado().getNombre()).isEqualTo("NO_ASISTIO");
        assertThat(asistencias.findAll().getFirst().getObservacion()).isNull();
    }

    // ---------- Criterio 7: no registrar dos veces ----------

    @Test
    void noPermiteRegistrarDosVecesLaAsistenciaDeUnaMismaCita() throws Exception {
        Long id = citaYaIniciada();
        registrar(id, medico.getId(), resultado("ASISTIO")).andExpect(status().isCreated());

        registrar(id, medico.getId(), resultado("ASISTIO"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La asistencia de esta cita ya fue registrada"));
        registrar(id, medico.getId(), resultado("NO_ASISTIO")).andExpect(status().isConflict());

        assertThat(asistencias.count()).isEqualTo(1);
        assertThat(citas.findById(id).orElseThrow().getEstado().getNombre()).isEqualTo("ASISTIDA");
    }

    @Test
    void dosRegistrosSimultaneosDeLaMismaCitaSoloGuardanUno() throws Exception {
        for (int intento = 0; intento < 5; intento++) {
            asistencias.deleteAll();
            Long id = cita(medico, LocalDateTime.now().minusHours(2L + intento), agendada);
            var salida = Executors.newFixedThreadPool(2);
            var arranque = new CountDownLatch(1);
            var primera = salida.submit(() -> {
                arranque.await();
                return registrar(id, medico.getId(), resultado("ASISTIO")).andReturn().getResponse().getStatus();
            });
            var segunda = salida.submit(() -> {
                arranque.await();
                return registrar(id, medico.getId(), resultado("NO_ASISTIO")).andReturn().getResponse().getStatus();
            });
            arranque.countDown();
            int a = primera.get();
            int b = segunda.get();
            salida.shutdown();

            assertThat(java.util.List.of(a, b)).containsExactlyInAnyOrder(201, 409);
            assertThat(asistencias.count()).isEqualTo(1);
        }
    }

    // ---------- Quien puede registrar y que citas se pueden registrar ----------

    @Test
    void soloElMedicoDeLaCitaPuedeRegistrarLaAsistencia() throws Exception {
        Long id = citaYaIniciada();

        registrar(id, otroMedico.getId(), resultado("ASISTIO"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo el médico de la cita puede registrar la asistencia"));
        registrar(id, null, resultado("ASISTIO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Se requiere el identificador del médico"));

        Medico baja = medicos.findById(medico.getId()).orElseThrow();
        baja.setActivo(false);
        medicos.saveAndFlush(baja);
        registrar(id, medico.getId(), resultado("ASISTIO")).andExpect(status().isForbidden());

        assertThat(asistencias.count()).isZero();
        assertThat(citas.findById(id).orElseThrow().getEstado().getNombre()).isEqualTo("AGENDADA");
    }

    @Test
    void rechazaCitasInexistentesCanceladasOQueNoHanComenzado() throws Exception {
        registrar(999999L, medico.getId(), resultado("ASISTIO"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Cita no encontrada"));
        registrar(0L, medico.getId(), resultado("ASISTIO")).andExpect(status().isBadRequest());

        Long anulada = cita(medico, LocalDateTime.now().minusHours(2), cancelada);
        registrar(anulada, medico.getId(), resultado("ASISTIO"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No se puede registrar la asistencia de una cita cancelada"));

        Long futura = cita(medico, LocalDateTime.now().plusHours(3), agendada);
        registrar(futura, medico.getId(), resultado("NO_ASISTIO"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("No se puede registrar la asistencia de una cita que aún no ha comenzado"));

        assertThat(asistencias.count()).isZero();
    }

    @Test
    void validaElCuerpoDeLaPeticion() throws Exception {
        Long id = citaYaIniciada();

        registrar(id, medico.getId(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El resultado es obligatorio"));
        registrar(id, medico.getId(), resultado("TAL_VEZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El resultado debe ser ASISTIO o NO_ASISTIO"));
        registrar(id, medico.getId(), "{\"resultado\":\"ASISTIO\",\"observacion\":\"" + "x".repeat(256) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La observación no puede superar 255 caracteres"));
        registrar(id, medico.getId(), "{").andExpect(status().isBadRequest());

        assertThat(asistencias.count()).isZero();
    }

    // ---------- Criterio 8: citas anteriores ----------

    @Test
    void consultaElEstadoDeAsistenciaDeLasCitasAnteriores() throws Exception {
        LocalDate hoy = LocalDate.now();
        Long asistio = cita(medico, hoy.minusDays(5).atTime(9, 0), agendada);
        Long falto = cita(medico, hoy.minusDays(4).atTime(9, 0), agendada);
        Long sinRegistro = cita(medico, hoy.minusDays(3).atTime(9, 0), agendada);
        cita(medico, hoy.minusDays(2).atTime(9, 0), cancelada);
        cita(medico, hoy.plusDays(2).atTime(9, 0), agendada);
        cita(otroMedico, hoy.minusDays(5).atTime(10, 0), agendada);
        registrar(asistio, medico.getId(), "{\"resultado\":\"ASISTIO\",\"observacion\":\"ok\"}").andExpect(status().isCreated());
        registrar(falto, medico.getId(), resultado("NO_ASISTIO")).andExpect(status().isCreated());

        String url = "/api/medicos/" + medico.getId() + "/asistencias";
        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].citaId").value(sinRegistro))
                .andExpect(jsonPath("$[0].asistencia").value("SIN_REGISTRAR"))
                .andExpect(jsonPath("$[0].fechaRegistro").value(nullValue()))
                .andExpect(jsonPath("$[1].citaId").value(falto))
                .andExpect(jsonPath("$[1].asistencia").value("NO_ASISTIO"))
                .andExpect(jsonPath("$[1].estadoCita").value("NO_ASISTIO"))
                .andExpect(jsonPath("$[2].citaId").value(asistio))
                .andExpect(jsonPath("$[2].asistencia").value("ASISTIO"))
                .andExpect(jsonPath("$[2].registradoPor").value(medico.getId()))
                .andExpect(jsonPath("$[2].observacion").value("ok"))
                .andExpect(jsonPath("$[2].paciente").value("Ana López"))
                .andExpect(jsonPath("$[2].medico").value("Laura Pérez"));

        mvc.perform(get(url + "?resultado=NO_ASISTIO"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].citaId").value(falto));
        mvc.perform(get(url + "?resultado=SIN_REGISTRAR"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].citaId").value(sinRegistro));
        mvc.perform(get(url + "?desde=" + hoy.minusDays(4) + "&hasta=" + hoy.minusDays(4)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].citaId").value(falto));
    }

    @Test
    void elHistorialNuncaIncluyeCitasFuturasAunqueElRangoLasCubra() throws Exception {
        cita(medico, LocalDateTime.now().plusDays(1), agendada);

        mvc.perform(get("/api/medicos/" + medico.getId() + "/asistencias?hasta=" + LocalDate.now().plusDays(30)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void validaLosParametrosYElMedicoEnLasConsultas() throws Exception {
        String url = "/api/medicos/" + medico.getId() + "/asistencias";
        mvc.perform(get(url + "?desde=2026-02-10&hasta=2026-02-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La fecha inicial no puede ser posterior a la final"));
        mvc.perform(get(url + "?resultado=TAL_VEZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El resultado debe ser ASISTIO, NO_ASISTIO o SIN_REGISTRAR"));
        mvc.perform(get(url + "?desde=no-es-fecha")).andExpect(status().isBadRequest());
        mvc.perform(MockMvcRequestBuilders.get("/api/medicos/999999/asistencias").header(ENCABEZADO, administrador.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
        mvc.perform(get("/api/medicos/999999/citas-del-dia")).andExpect(status().isNotFound());
        mvc.perform(get("/api/medicos/0/citas-del-dia")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/medicos/abc/citas-del-dia")).andExpect(status().isBadRequest());
    }

    @Test
    void laTablaDeAsistenciasConservaElResultadoAunqueLaCitaCambieDeEstado() throws Exception {
        Long id = citaYaIniciada();
        registrar(id, medico.getId(), resultado("NO_ASISTIO")).andExpect(status().isCreated());

        mvc.perform(get("/api/citas/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value(is("NO_ASISTIO")));
    }

    // ---------- Criterio 8: solo personal medico autorizado consulta el historial ----------

    private ResultActions historialComo(Long solicitante, Long deMedico) throws Exception {
        var peticion = MockMvcRequestBuilders.get("/api/medicos/" + deMedico + "/asistencias");
        if (solicitante != null) {
            peticion.header(ENCABEZADO, solicitante);
        }
        return mvc.perform(peticion);
    }

    @Test
    void elHistorialExigeIdentificarAlMedicoQueConsulta() throws Exception {
        historialComo(null, medico.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Se requiere el identificador del médico"));
    }

    @Test
    void unMedicoAutorizadoConsultaSuPropioHistorial() throws Exception {
        cita(medico, LocalDateTime.now().minusDays(1), agendada);

        historialComo(medico.getId(), medico.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].asistencia").value("SIN_REGISTRAR"));
    }

    @Test
    void quienNoTieneElPermisoDeVerLaAgendaNoConsultaElHistorial() throws Exception {
        cita(medico, LocalDateTime.now().minusDays(1), agendada);
        String sinPermiso = "No tiene permiso para consultar la asistencia de las citas";

        // Rol sin permisos.
        accesos.deleteAll();
        darAcceso(medico.getId(), 3, true);
        historialComo(medico.getId(), medico.getId())
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.mensaje").value(sinPermiso));

        // Acceso desactivado.
        accesos.deleteAll();
        darAcceso(medico.getId(), 2, false);
        historialComo(medico.getId(), medico.getId()).andExpect(status().isForbidden());

        // Sin ningun rol asignado.
        accesos.deleteAll();
        historialComo(medico.getId(), medico.getId()).andExpect(status().isForbidden());

        // Profesional inexistente.
        historialComo(999999L, medico.getId()).andExpect(status().isForbidden());
    }

    @Test
    void unMedicoDadoDeBajaNoConsultaElHistorial() throws Exception {
        Medico baja = medicos.findById(medico.getId()).orElseThrow();
        baja.setActivo(false);
        medicos.saveAndFlush(baja);

        historialComo(medico.getId(), medico.getId()).andExpect(status().isForbidden());
    }

    @Test
    void soloQuienAdministraMedicosConsultaElHistorialDeOtro() throws Exception {
        cita(medico, LocalDateTime.now().minusDays(1), agendada);

        historialComo(otroMedico.getId(), medico.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje")
                        .value("Solo puede consultar el historial de asistencia de sus propias citas"));
        historialComo(administrador.getId(), medico.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void laAutorizacionSeEvaluaAntesDeRevelarSiElMedicoExiste() throws Exception {
        historialComo(medico.getId(), 999999L).andExpect(status().isForbidden());
        historialComo(administrador.getId(), 999999L).andExpect(status().isNotFound());
    }
}
