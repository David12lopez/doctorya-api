package com.doctorya;

import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.dtos.CrearCitaResponse;
import com.doctorya.entities.Cita;
import com.doctorya.entities.Especialidad;
import com.doctorya.entities.EstadoCita;
import com.doctorya.entities.EstadoOferta;
import com.doctorya.entities.Medico;
import com.doctorya.entities.MedicoEspecialidad;
import com.doctorya.entities.OfertaListaEspera;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.PaisTelefono;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IEstadoCitaRepository;
import com.doctorya.repositories.IHorarioLiberadoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IOfertaListaEsperaRepository;
import com.doctorya.repositories.IPaisTelefonoRepository;
import com.doctorya.repositories.ISolicitudListaEsperaRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import com.doctorya.services.ICitaService;
import com.doctorya.services.IListaEsperaService;
import com.doctorya.services.INotificacionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.regex.Matcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Pruebas de la HU06 - Gestionar listas de espera de citas medicas.
@SpringBootTest
@AutoConfigureMockMvc
class ListaEsperaApiTests {

    private static final int MEDICINA_GENERAL = 1;
    private static final int PEDIATRIA = 2;

    @Autowired private MockMvc mvc;
    @Autowired private IOfertaListaEsperaRepository ofertas;
    @Autowired private IHorarioLiberadoRepository horarios;
    @Autowired private ISolicitudListaEsperaRepository solicitudes;
    @Autowired private IPacienteRepository pacientes;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IMedicoEspecialidadRepository medicoEspecialidades;
    @Autowired private IEspecialidadRepository especialidades;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IPaisTelefonoRepository paises;
    @Autowired private IListaEsperaService listaEsperaService;
    @Autowired private INotificacionService notificacionService;
    @Autowired private ICitaRepository citas;
    @Autowired private IEstadoCitaRepository estadosCita;
    // La creacion real de citas (horario habilitado por HU11) se prueba en CitaApiTests: aqui se simula.
    @MockitoBean private ICitaService citaService;

    private Long medicoA;
    private Long medicoB;

    @BeforeEach
    void preparar() {
        limpiar();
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
        guardarEspecialidad(MEDICINA_GENERAL, "Medicina general");
        guardarEspecialidad(PEDIATRIA, "Pediatría");
        medicoA = crearMedico("Laura", "1000001", "RM-A");
        medicoB = crearMedico("Carlos", "1000002", "RM-B");
        // Desde HU11 el medico debe tener asignada la especialidad para poder elegirlo.
        asignarEspecialidades(medicoA, MEDICINA_GENERAL, PEDIATRIA);
        asignarEspecialidades(medicoB, MEDICINA_GENERAL, PEDIATRIA);
        when(citaService.crearCita(any())).thenReturn(new CrearCitaResponse("Cita agendada", 99L));
    }

    private EstadoCita estadoAgendada() {
        return estadosCita.findById(1).orElseGet(() -> {
            EstadoCita estado = new EstadoCita();
            estado.setId(1);
            estado.setNombre("AGENDADA");
            return estadosCita.save(estado);
        });
    }

    // Se limpia tambien al final para no dejar datos que bloqueen las otras pruebas.
    @AfterEach
    void limpiar() {
        citas.deleteAll();
        ofertas.deleteAll();
        horarios.deleteAll();
        solicitudes.deleteAll();
        pacientes.deleteAll();
        medicoEspecialidades.deleteAll();
        medicos.deleteAll();
    }

    // ------------------------------------------------------------------ datos

    private void guardarEspecialidad(int id, String nombre) {
        Especialidad e = new Especialidad();
        e.setId(id);
        e.setNombre(nombre);
        especialidades.save(e);
    }

    private Long crearMedico(String nombre, String documento, String registro) {
        Medico m = new Medico();
        m.setNombres(nombre);
        m.setApellidos("Pérez");
        m.setTipoDocumento(tipos.findById(1).orElseThrow());
        m.setNumeroDocumento(documento);
        m.setCorreo(nombre.toLowerCase() + "@doctorya.com");
        m.setPaisTelefono(paises.findById(1).orElseThrow());
        m.setTelefono("3000000000");
        m.setRegistroMedico(registro);
        return medicos.save(m).getId();
    }

    private void asignarEspecialidades(Long medicoId, int... especialidadIds) {
        Medico medico = medicos.findById(medicoId).orElseThrow();
        for (int id : especialidadIds) {
            medicoEspecialidades.save(new MedicoEspecialidad(medico, especialidades.findById(id).orElseThrow()));
        }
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

    private String inscripcion(Integer pacienteId, int especialidadId, Long medicoId) {
        return """
                {"pacienteId":%d,"especialidadId":%d,"medicoId":%s}
                """.formatted(pacienteId, especialidadId, medicoId == null ? "null" : medicoId);
    }

    private Long inscribir(Integer pacienteId, int especialidadId, Long medicoId) throws Exception {
        MvcResult r = mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(pacienteId, especialidadId, medicoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Paciente inscrito en la lista de espera"))
                .andReturn();
        return extraerLong(r.getResponse().getContentAsString(), "id");
    }

    private String horario(Long medicoId, int especialidadId, LocalDateTime fechaHora) {
        return """
                {"medicoId":%d,"especialidadId":%d,"fechaHora":"%s"}
                """.formatted(medicoId, especialidadId, fechaHora.withNano(0));
    }

    // Registra un horario liberado y devuelve el id de la oferta enviada (o null).
    private Long liberarHorario(Long medicoId, int especialidadId, int diasAdelante) throws Exception {
        MvcResult r = mvc.perform(post("/api/listas-espera/horarios-liberados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(horario(medicoId, especialidadId,
                                LocalDateTime.now().plusDays(diasAdelante).withHour(9).withMinute(0))))
                .andExpect(status().isCreated())
                .andReturn();
        String json = r.getResponse().getContentAsString();
        return json.contains("\"oferta\":null") ? null : extraerLong(json, "id");
    }

    // Toma el primer campo numerico con ese nombre dentro del JSON.
    private Long extraerLong(String json, String campo) {
        Matcher m = java.util.regex.Pattern.compile("\"" + campo + "\":(\\d+)").matcher(json);
        assertThat(m.find()).isTrue();
        return Long.valueOf(m.group(1));
    }

    // ------------------------------------------------------------------ pruebas

    @Test
    void listaLasEspecialidades() throws Exception {
        mvc.perform(get("/api/especialidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].nombre").value("Pediatría"));
    }

    // Criterios 1, 2, 3 y 4.
    @Test
    void inscribeConEspecialidadYMedicoEnOrdenDeRegistro() throws Exception {
        Integer ana = crearPaciente("Ana", "111111");
        Integer luis = crearPaciente("Luis", "222222");
        Long primera = inscribir(ana, MEDICINA_GENERAL, medicoA);
        inscribir(luis, MEDICINA_GENERAL, null);

        mvc.perform(get("/api/listas-espera/{id}", primera))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paciente").value("Ana Gómez"))
                .andExpect(jsonPath("$.documentoPaciente").value("111111"))
                .andExpect(jsonPath("$.especialidad").value("Medicina general"))
                .andExpect(jsonPath("$.medico").value("Laura Pérez"))
                .andExpect(jsonPath("$.fechaInscripcion").isNotEmpty())
                .andExpect(jsonPath("$.estado").value("EN_ESPERA"))
                .andExpect(jsonPath("$.posicion").value(1));

        mvc.perform(get("/api/listas-espera").param("especialidadId", "1"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].paciente").value("Ana Gómez"))
                .andExpect(jsonPath("$[1].paciente").value("Luis Gómez"))
                .andExpect(jsonPath("$[1].medico").value("Cualquier médico"))
                .andExpect(jsonPath("$[1].posicion").value(2));

        // Filtro por medico B: Ana eligio al medico A, solo aparece Luis.
        mvc.perform(get("/api/listas-espera").param("especialidadId", "1")
                        .param("medicoId", medicoB.toString()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].paciente").value("Luis Gómez"));
    }

    @Test
    void validaDatosYEvitaInscripcionRepetida() throws Exception {
        Integer ana = crearPaciente("Ana", "111111");
        inscribir(ana, MEDICINA_GENERAL, medicoA);

        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(ana, MEDICINA_GENERAL, medicoA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El paciente ya está en esta lista de espera"));
        // Misma especialidad con otro medico si se permite.
        inscribir(ana, MEDICINA_GENERAL, medicoB);

        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(99999, MEDICINA_GENERAL, null)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Paciente no encontrado"));
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(ana, 99, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos inválidos"));
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(ana, MEDICINA_GENERAL, 99999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Médico no encontrado"));
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pacienteId\":" + ana + "}"))
                .andExpect(status().isBadRequest());
    }

    // Criterios 5, 6 y 7.
    @Test
    void horarioLiberadoSeOfreceAlPrimeroQueSirveYSeNotifica() throws Exception {
        Integer ana = crearPaciente("Ana", "111111");
        Integer luis = crearPaciente("Luis", "222222");
        Integer sara = crearPaciente("Sara", "333333");
        inscribir(ana, MEDICINA_GENERAL, medicoA); // quiere al medico A
        Long solicitudLuis = inscribir(luis, MEDICINA_GENERAL, null); // cualquier medico
        inscribir(sara, PEDIATRIA, null); // otra especialidad

        // Se libera un horario del medico B: Ana no sirve, Sara es de otra especialidad.
        Long ofertaId = liberarHorario(medicoB, MEDICINA_GENERAL, 3);
        assertThat(ofertaId).isNotNull();

        mvc.perform(get("/api/listas-espera/ofertas/{id}", ofertaId))
                .andExpect(jsonPath("$.paciente").value("Luis Gómez"))
                .andExpect(jsonPath("$.medico").value("Carlos Pérez"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.canalNotificacion").value("SIMULADA"))
                .andExpect(jsonPath("$.fechaLimiteRespuesta").isNotEmpty());
        mvc.perform(get("/api/listas-espera/{id}", solicitudLuis))
                .andExpect(jsonPath("$.estado").value("NOTIFICADO"));

        // La notificacion lleva el horario y las instrucciones para confirmar.
        OfertaListaEspera oferta = ofertas.findById(ofertaId).orElseThrow();
        String mensaje = notificacionService.construirMensaje(oferta);
        assertThat(mensaje).contains("Luis", "Medicina general", "Carlos Pérez", "a las 09:00",
                "/api/listas-espera/ofertas/" + ofertaId + "/aceptar",
                "/api/listas-espera/ofertas/" + ofertaId + "/rechazar");
    }

    @Test
    void horarioSinPacientesQuedaDisponibleYSeOfreceAlInscribirse() throws Exception {
        mvc.perform(post("/api/listas-espera/horarios-liberados").contentType(MediaType.APPLICATION_JSON)
                        .content(horario(medicoA, PEDIATRIA, LocalDateTime.now().plusDays(2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoHorario").value("DISPONIBLE"))
                .andExpect(jsonPath("$.oferta").value(nullValue()));

        Long solicitud = inscribir(crearPaciente("Ana", "111111"), PEDIATRIA, null);
        mvc.perform(get("/api/listas-espera/{id}", solicitud))
                .andExpect(jsonPath("$.estado").value("NOTIFICADO"));
    }

    @Test
    void rechazaHorariosInvalidosORepetidos() throws Exception {
        mvc.perform(post("/api/listas-espera/horarios-liberados").contentType(MediaType.APPLICATION_JSON)
                        .content(horario(medicoA, MEDICINA_GENERAL, LocalDateTime.now().minusDays(1))))
                .andExpect(status().isBadRequest());
        LocalDateTime fecha = LocalDateTime.now().plusDays(5);
        mvc.perform(post("/api/listas-espera/horarios-liberados").contentType(MediaType.APPLICATION_JSON)
                        .content(horario(medicoA, MEDICINA_GENERAL, fecha)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/listas-espera/horarios-liberados").contentType(MediaType.APPLICATION_JSON)
                        .content(horario(medicoA, MEDICINA_GENERAL, fecha)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El horario ya fue registrado"));
    }

    // Criterios 8 y 10.
    @Test
    void aceptarConfirmaLaCitaYRetiraDeLaLista() throws Exception {
        Long solicitud = inscribir(crearPaciente("Ana", "111111"), MEDICINA_GENERAL, null);
        inscribir(crearPaciente("Luis", "222222"), MEDICINA_GENERAL, null);
        Long ofertaId = liberarHorario(medicoA, MEDICINA_GENERAL, 3);

        mvc.perform(post("/api/listas-espera/ofertas/{id}/aceptar", ofertaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Cita confirmada. El paciente salió de la lista de espera"))
                .andExpect(jsonPath("$.oferta.estado").value("ACEPTADA"))
                .andExpect(jsonPath("$.oferta.citaId").value(99));
        // Se pidio crear la cita del paciente con el medico y la hora del horario liberado.
        ArgumentCaptor<CrearCitaRequest> pedido = ArgumentCaptor.forClass(CrearCitaRequest.class);
        verify(citaService).crearCita(pedido.capture());
        assertThat(pedido.getValue().getMedicoId()).isEqualTo(medicoA);
        assertThat(pedido.getValue().getEspecialidadId()).isEqualTo(MEDICINA_GENERAL);
        assertThat(pedido.getValue().getFechaHoraInicio())
                .isEqualTo(ofertas.findById(ofertaId).orElseThrow().getHorario().getFechaHora());

        mvc.perform(get("/api/listas-espera/{id}", solicitud))
                .andExpect(jsonPath("$.estado").value("ASIGNADA"))
                .andExpect(jsonPath("$.posicion").value(nullValue()))
                .andExpect(jsonPath("$.fechaRetiro").isNotEmpty());
        // Solo queda Luis, que ahora es el primero.
        mvc.perform(get("/api/listas-espera").param("especialidadId", "1"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].paciente").value("Luis Gómez"))
                .andExpect(jsonPath("$[0].posicion").value(1));

        // No se puede responder dos veces.
        mvc.perform(post("/api/listas-espera/ofertas/{id}/rechazar", ofertaId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La oferta ya no está disponible"));
    }

    @Test
    void siElHorarioYaFueReservadoLaOfertaNoSirveYElPacienteConservaSuLugar() throws Exception {
        Long solicitud = inscribir(crearPaciente("Ana", "111111"), MEDICINA_GENERAL, null);
        Long ofertaId = liberarHorario(medicoA, MEDICINA_GENERAL, 3);
        // Otra persona reservo ese mismo horario mientras Ana decidia.
        OfertaListaEspera oferta = ofertas.findById(ofertaId).orElseThrow();
        Cita ocupada = new Cita();
        ocupada.setPaciente(pacientes.findById(crearPaciente("Pedro", "333333")).orElseThrow());
        ocupada.setMedico(medicos.findById(medicoA).orElseThrow());
        ocupada.setEspecialidad(especialidades.findById(MEDICINA_GENERAL).orElseThrow());
        ocupada.setFechaHoraInicio(oferta.getHorario().getFechaHora());
        ocupada.setDuracionMin(30);
        ocupada.setEstado(estadoAgendada());
        ocupada.setSlotOcupado(1);
        citas.save(ocupada);

        mvc.perform(post("/api/listas-espera/ofertas/{id}/aceptar", ofertaId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("El horario ya no está disponible. Sigue en la lista de espera"));

        verify(citaService, never()).crearCita(any());
        assertThat(ofertas.findById(ofertaId).orElseThrow().getEstado()).isEqualTo(EstadoOferta.VENCIDA);
        mvc.perform(get("/api/listas-espera/{id}", solicitud))
                .andExpect(jsonPath("$.estado").value("EN_ESPERA"));
    }

    @Test
    void siNoSePuedeCrearLaCitaLaOfertaSigueDisponible() throws Exception {
        inscribir(crearPaciente("Ana", "111111"), MEDICINA_GENERAL, null);
        Long ofertaId = liberarHorario(medicoA, MEDICINA_GENERAL, 3);
        when(citaService.crearCita(any())).thenThrow(
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Horario no disponible, seleccione otro"));

        mvc.perform(post("/api/listas-espera/ofertas/{id}/aceptar", ofertaId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Horario no disponible, seleccione otro"));

        assertThat(ofertas.findById(ofertaId).orElseThrow().getEstado()).isEqualTo(EstadoOferta.PENDIENTE);
    }

    // Criterios 8 y 9 (rechazo).
    @Test
    void rechazarPasaElHorarioAlSiguienteYConservaElLugar() throws Exception {
        Long solicitudAna = inscribir(crearPaciente("Ana", "111111"), MEDICINA_GENERAL, null);
        inscribir(crearPaciente("Luis", "222222"), MEDICINA_GENERAL, null);
        Long ofertaAna = liberarHorario(medicoA, MEDICINA_GENERAL, 3);

        MvcResult r = mvc.perform(post("/api/listas-espera/ofertas/{id}/rechazar", ofertaAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Oferta rechazada. El horario se ofreció al siguiente paciente"))
                .andExpect(jsonPath("$.siguienteOferta.paciente").value("Luis Gómez"))
                .andReturn();
        Long ofertaLuis = extraerLong(r.getResponse().getContentAsString(), "id");

        // Ana sigue en la lista, en su mismo lugar.
        mvc.perform(get("/api/listas-espera/{id}", solicitudAna))
                .andExpect(jsonPath("$.estado").value("EN_ESPERA"))
                .andExpect(jsonPath("$.posicion").value(1));

        // Luis tambien rechaza y ya no hay a quien ofrecerlo (Ana ya lo rechazo).
        mvc.perform(post("/api/listas-espera/ofertas/{id}/rechazar", ofertaLuis))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Oferta rechazada. No hay más pacientes en espera para este horario"))
                .andExpect(jsonPath("$.siguienteOferta").value(nullValue()));
    }

    // Criterio 9 (sin respuesta dentro del tiempo establecido).
    @Test
    void ofertaSinRespuestaVenceYPasaAlSiguiente() throws Exception {
        Long solicitudAna = inscribir(crearPaciente("Ana", "111111"), MEDICINA_GENERAL, null);
        inscribir(crearPaciente("Luis", "222222"), MEDICINA_GENERAL, null);
        Long ofertaAna = liberarHorario(medicoA, MEDICINA_GENERAL, 3);

        // Simula que el plazo ya paso.
        OfertaListaEspera oferta = ofertas.findById(ofertaAna).orElseThrow();
        oferta.setFechaLimite(LocalDateTime.now().minusMinutes(1));
        ofertas.save(oferta);

        mvc.perform(post("/api/listas-espera/ofertas/{id}/aceptar", ofertaAna))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El tiempo para responder la oferta ya venció"));

        assertThat(listaEsperaService.procesarOfertasVencidas()).isEqualTo(1);
        assertThat(ofertas.findById(ofertaAna).orElseThrow().getEstado()).isEqualTo(EstadoOferta.VENCIDA);
        assertThat(ofertas.findAll()).anyMatch(o -> o.getEstado() == EstadoOferta.PENDIENTE
                && o.getSolicitud().getPaciente().getNombres().equals("Luis"));
        mvc.perform(get("/api/listas-espera/{id}", solicitudAna))
                .andExpect(jsonPath("$.estado").value("EN_ESPERA"));
    }

    @Test
    void pacientePuedeRetirarseDeLaLista() throws Exception {
        Long solicitudAna = inscribir(crearPaciente("Ana", "111111"), MEDICINA_GENERAL, null);
        inscribir(crearPaciente("Luis", "222222"), MEDICINA_GENERAL, null);
        liberarHorario(medicoA, MEDICINA_GENERAL, 3);

        // Ana tenia el horario ofrecido; al retirarse pasa a Luis.
        mvc.perform(delete("/api/listas-espera/{id}", solicitudAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Solicitud retirada de la lista de espera"));
        mvc.perform(get("/api/listas-espera/{id}", solicitudAna))
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        assertThat(ofertas.findAll()).anyMatch(o -> o.getEstado() == EstadoOferta.PENDIENTE
                && o.getSolicitud().getPaciente().getNombres().equals("Luis"));

        mvc.perform(delete("/api/listas-espera/{id}", solicitudAna))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/listas-espera/{id}", 99999))
                .andExpect(status().isNotFound());
    }

    @Test
    void inscribirConDatosInvalidosIndicaQueCamposFallaron() throws Exception {
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("El paciente es obligatorio")))
                .andExpect(jsonPath("$.mensaje", containsString("La especialidad es obligatoria")));
    }

    @Test
    void horarioLiberadoConDatosInvalidosIndicaQueCamposFallaron() throws Exception {
        mvc.perform(post("/api/listas-espera/horarios-liberados")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("El médico es obligatorio")))
                .andExpect(jsonPath("$.mensaje", containsString("La fecha y hora son obligatorias")));
    }

    @Test
    void noInscribeConUnMedicoQueNoAtiendeLaEspecialidad() throws Exception {
        Long soloGeneral = crearMedico("Marta", "1000003", "RM-C");
        asignarEspecialidades(soloGeneral, MEDICINA_GENERAL);
        Integer ana = crearPaciente("Ana", "1112223");

        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(ana, PEDIATRIA, soloGeneral)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El médico no atiende la especialidad seleccionada"));
        // Sin medico preferido y con un medico que si atiende la especialidad si se permite.
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(ana, PEDIATRIA, null)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/listas-espera").contentType(MediaType.APPLICATION_JSON)
                        .content(inscripcion(ana, MEDICINA_GENERAL, soloGeneral)))
                .andExpect(status().isCreated());
    }

    @Test
    void noRegistraUnHorarioLiberadoDeUnMedicoQueNoAtiendeLaEspecialidad() throws Exception {
        Long soloGeneral = crearMedico("Marta", "1000003", "RM-C");
        asignarEspecialidades(soloGeneral, MEDICINA_GENERAL);

        mvc.perform(post("/api/listas-espera/horarios-liberados").contentType(MediaType.APPLICATION_JSON)
                        .content(horario(soloGeneral, PEDIATRIA, LocalDateTime.now().plusDays(3))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El médico no atiende la especialidad seleccionada"));
    }
}
