package com.doctorya;

import com.doctorya.entities.*;
import com.doctorya.repositories.*;
import com.doctorya.services.DatosRecordatorio;
import com.doctorya.services.IEnvioSms;
import com.doctorya.services.PlantillaRecordatorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.doctorya.services.CitaCancelada;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// HU04 - Recibir recordatorios de citas medicas.
// El servidor de correo y el proveedor de SMS se simulan con Mockito para comprobar que se
// envian y para provocar fallos.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:hu04_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@RecordApplicationEvents
class RecordatorioCitaApiTests {

    private static final String PROCESAR = "/api/recordatorios/procesar";
    private static final String RECORDATORIOS = "/api/citas/{id}/recordatorios";

    @Autowired private MockMvc mvc;
    @Autowired private ApplicationEvents eventos;
    @Autowired private DatosDePrueba datos;
    @Autowired private IRecordatorioCitaRepository recordatorios;
    @Autowired private ICitaRepository citas;
    @Autowired private IEstadoCitaRepository estados;
    @Autowired private IMedicoRepository medicos;
    @Autowired private IPacienteRepository pacientes;
    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IEspecialidadRepository especialidades;

    @MockitoBean private JavaMailSender correo;
    @MockitoBean private IEnvioSms sms;

    private Medico medico;
    private Paciente paciente;
    private EstadoCita agendada;

    @BeforeEach
    void preparar() {
        recordatorios.deleteAll();
        citas.deleteAll();
        medicos.deleteAll();
        pacientes.deleteAll();
        datos.catalogos();
        agendada = guardarEstado(1, "AGENDADA");
        guardarEstado(2, "CANCELADA");
        medico = medicos.findById(datos.crearMedico("Laura", "1000001", "RM-HU04")).orElseThrow();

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

    private EstadoCita guardarEstado(int id, String nombre) {
        EstadoCita e = new EstadoCita();
        e.setId(id);
        e.setNombre(nombre);
        return estados.save(e);
    }

    // Cita agendada que empieza dentro de las horas indicadas (negativas = ya paso).
    private Long citaEn(long minutos) {
        Cita c = new Cita();
        c.setPaciente(paciente);
        c.setMedico(medico);
        c.setEspecialidad(especialidades.findById(DatosDePrueba.MEDICINA_GENERAL).orElseThrow());
        c.setFechaHoraInicio(LocalDateTime.now().plusMinutes(minutos).truncatedTo(ChronoUnit.MINUTES));
        c.setDuracionMin(30);
        c.setEstado(agendada);
        c.setSlotOcupado(1);
        return citas.save(c).getCitaId();
    }

    // ---------- Envio del recordatorio (criterios 1, 2, 3, 4 y 8) ----------

    @Test
    void enviaRecordatorioPorCorreoYSmsAUnaCitaDentroDeLas24Horas() throws Exception {
        Long cita = citaEn(180);

        mvc.perform(post(PROCESAR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Revisión de recordatorios completada"))
                .andExpect(jsonPath("$.citasRevisadas").value(1))
                .andExpect(jsonPath("$.recordatoriosEnviados").value(2))
                .andExpect(jsonPath("$.recordatoriosFallidos").value(0));

        ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(correo).send(enviado.capture());
        SimpleMailMessage mensaje = enviado.getValue();
        LocalDateTime inicio = citas.findById(cita).orElseThrow().getFechaHoraInicio();
        String hora = "%02d:%02d".formatted(inicio.getHour(), inicio.getMinute());
        assertThat(mensaje.getTo()).containsExactly("ana@correo.com");
        assertThat(mensaje.getSubject()).contains("Recordatorio").contains("cita médica próxima");
        assertThat(mensaje.getText())
                .contains("Hola Ana López")
                .contains("Te recordamos que tienes una cita médica próxima")
                .contains("Especialidad: Medicina general")
                .contains("Médico: Laura Pérez")
                .contains("Hora: " + hora)
                .contains(String.valueOf(inicio.getYear()));
        verify(sms).enviar(eq("3001234567"), org.mockito.ArgumentMatchers.contains("Medicina general"));

        mvc.perform(get(RECORDATORIOS, cita))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].canal", containsInAnyOrder("EMAIL", "SMS")))
                .andExpect(jsonPath("$[*].estado", everyItem(is("ENVIADO"))))
                .andExpect(jsonPath("$[*].tipo", everyItem(is("ANTICIPACION_24H"))))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].destino", contains("ana@correo.com")))
                .andExpect(jsonPath("$[?(@.canal=='SMS')].destino", contains("3001234567")));
    }

    @Test
    void incluyeLaCitaQueEmpiezaJustoAntesDeCumplirse24Horas() throws Exception {
        citaEn(23 * 60 + 50);
        mvc.perform(post(PROCESAR)).andExpect(jsonPath("$.citasRevisadas").value(1));
    }

    @Test
    void noEnviaACitasFueraDeLaVentanaNiACitasPasadas() throws Exception {
        citaEn(30 * 60);
        citaEn(-60);
        mvc.perform(post(PROCESAR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("No hay citas próximas pendientes de recordatorio"))
                .andExpect(jsonPath("$.citasRevisadas").value(0));
        verifyNoInteractions(correo, sms);
    }

    @Test
    void noRepiteElRecordatorioEnRevisionesSiguientes() throws Exception {
        Long cita = citaEn(120);
        mvc.perform(post(PROCESAR)).andExpect(jsonPath("$.recordatoriosEnviados").value(2));
        mvc.perform(post(PROCESAR))
                .andExpect(jsonPath("$.citasRevisadas").value(1))
                .andExpect(jsonPath("$.recordatoriosEnviados").value(0));
        verify(correo, times(1)).send(any(SimpleMailMessage.class));
        verify(sms, times(1)).enviar(anyString(), anyString());
        mvc.perform(get(RECORDATORIOS, cita)).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void sinProveedorRealElSmsQuedaSimulado() throws Exception {
        when(sms.esSimulado()).thenReturn(true);
        Long cita = citaEn(60);
        mvc.perform(post(PROCESAR)).andExpect(status().isOk());
        mvc.perform(get(RECORDATORIOS, cita))
                .andExpect(jsonPath("$[?(@.canal=='SMS')].estado", contains("SIMULADO")));
    }

    // ---------- Citas canceladas (criterios 5 y 6) ----------

    @Test
    void noEnviaRecordatoriosAUnaCitaCancelada() throws Exception {
        Long cita = citaEn(180);
        mvc.perform(patch("/api/citas/{id}/cancelacion", cita))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Cita cancelada"))
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mvc.perform(post(PROCESAR)).andExpect(jsonPath("$.citasRevisadas").value(0));
        verifyNoInteractions(correo, sms);
        mvc.perform(get(RECORDATORIOS, cita)).andExpect(jsonPath("$", hasSize(0)));
        Cita cancelada = citas.findById(cita).orElseThrow();
        assertThat(cancelada.getSlotOcupado()).isNull();
    }

    @Test
    void noEnviaSiElPacienteFueDadoDeBaja() throws Exception {
        citaEn(180);
        paciente.setActivo(false);
        pacientes.save(paciente);
        mvc.perform(post(PROCESAR)).andExpect(jsonPath("$.recordatoriosEnviados").value(0));
        verifyNoInteractions(correo, sms);
    }

    @Test
    void cancelarValidaLaCita() throws Exception {
        mvc.perform(patch("/api/citas/{id}/cancelacion", 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Cita no encontrada"));

        Long cita = citaEn(180);
        mvc.perform(patch("/api/citas/{id}/cancelacion", cita)).andExpect(status().isOk());
        // Cancelar publica el horario liberado para la lista de espera; las cancelaciones rechazadas no.
        assertThat(eventos.stream(CitaCancelada.class).count()).isEqualTo(1);
        mvc.perform(patch("/api/citas/{id}/cancelacion", cita))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La cita ya está cancelada"));

        Long pasada = citaEn(-120);
        mvc.perform(patch("/api/citas/{id}/cancelacion", pasada))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No es posible cancelar una cita que ya pasó"));
        assertThat(eventos.stream(CitaCancelada.class).count()).isEqualTo(1);
    }

    // ---------- Errores de envio (criterio 7) ----------

    @Test
    void unFalloDelCorreoQuedaRegistradoYSeReintentaEnLaSiguienteRevision() throws Exception {
        Long cita = citaEn(180);
        doThrow(new MailSendException("Servidor SMTP no disponible"))
                .when(correo).send(any(SimpleMailMessage.class));

        mvc.perform(post(PROCESAR))
                .andExpect(jsonPath("$.recordatoriosEnviados").value(1))
                .andExpect(jsonPath("$.recordatoriosFallidos").value(1));
        mvc.perform(get(RECORDATORIOS, cita))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].estado", contains("FALLIDO")))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].detalleError", contains("Servidor SMTP no disponible")))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].intentos", contains(1)))
                .andExpect(jsonPath("$[?(@.canal=='SMS')].estado", contains("ENVIADO")));

        // El servidor vuelve a funcionar: solo se reintenta el correo.
        doNothing().when(correo).send(any(SimpleMailMessage.class));
        mvc.perform(post(PROCESAR)).andExpect(jsonPath("$.recordatoriosEnviados").value(1));
        mvc.perform(get(RECORDATORIOS, cita))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].estado", contains("ENVIADO")))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].intentos", contains(2)))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].detalleError", contains(nullValue())));
        verify(sms, times(1)).enviar(anyString(), anyString());
    }

    @Test
    void dejaDeReintentarAlLlegarAlMaximoDeIntentos() throws Exception {
        Long cita = citaEn(180);
        doThrow(new MailSendException("Buzón inexistente")).when(correo).send(any(SimpleMailMessage.class));
        for (int i = 0; i < 5; i++) {
            mvc.perform(post(PROCESAR)).andExpect(status().isOk());
        }
        verify(correo, times(3)).send(any(SimpleMailMessage.class));
        mvc.perform(get(RECORDATORIOS, cita))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].estado", contains("FALLIDO")))
                .andExpect(jsonPath("$[?(@.canal=='EMAIL')].intentos", contains(3)));
    }

    @Test
    void unFalloDelSmsNoImpideElCorreo() throws Exception {
        Long cita = citaEn(180);
        doThrow(new IllegalStateException("Proveedor de SMS sin saldo")).when(sms).enviar(anyString(), anyString());

        mvc.perform(post(PROCESAR))
                .andExpect(jsonPath("$.recordatoriosEnviados").value(1))
                .andExpect(jsonPath("$.recordatoriosFallidos").value(1));
        verify(correo).send(any(SimpleMailMessage.class));
        mvc.perform(get(RECORDATORIOS, cita))
                .andExpect(jsonPath("$[?(@.canal=='SMS')].estado", contains("FALLIDO")))
                .andExpect(jsonPath("$[?(@.canal=='SMS')].detalleError", contains("Proveedor de SMS sin saldo")));
    }

    // ---------- Consulta de recordatorios ----------

    @Test
    void consultarRecordatoriosDeCitaInexistenteDevuelve404() throws Exception {
        mvc.perform(get(RECORDATORIOS, 99999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Cita no encontrada"));
    }

    @Test
    void idDeCitaNoNumericoDevuelve400() throws Exception {
        mvc.perform(get(RECORDATORIOS, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Datos inválidos"));
    }

    // ---------- Plantilla (criterios 4 y 8) ----------

    @Test
    void laPlantillaIncluyeFechaHoraEspecialidadYMedico() {
        PlantillaRecordatorio plantilla = new PlantillaRecordatorio();
        DatosRecordatorio d = new DatosRecordatorio("Ana López", "ana@correo.com", "3001234567",
                "Pediatría", "Laura Pérez", LocalDateTime.of(2026, 12, 15, 15, 30));

        assertThat(plantilla.cuerpoCorreo(d))
                .contains("martes 15 de diciembre de 2026")
                .contains("15:30")
                .contains("Pediatría")
                .contains("Laura Pérez");
        assertThat(plantilla.textoSms(d))
                .isEqualTo("DoctorYa: recordatorio de tu cita de Pediatría con Laura Pérez el 15/12/2026 a las 15:30.")
                .hasSizeLessThanOrEqualTo(160);
    }
}
