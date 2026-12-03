package com.doctorya;

import com.doctorya.dtos.ConfirmacionCita;
import com.doctorya.services.IConfirmacionCitaService;
import com.doctorya.services.PlantillaConfirmacion;
import com.doctorya.services.impl.ConfirmacionCitaServiceImpl;
import com.doctorya.services.impl.CorreoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Pruebas de la confirmacion de citas (HU03): plantillas y envio por correo y SMS.
// No arrancan Spring ni usan base de datos: el servidor de correo se simula con Mockito.
@SuppressWarnings("unchecked")
class ConfirmacionCitaTests {

    private final PlantillaConfirmacion plantilla = new PlantillaConfirmacion();
    private JavaMailSender sender;
    private ConfirmacionCitaServiceImpl servicio;

    @BeforeEach
    void preparar() {
        sender = mock(JavaMailSender.class);
        ObjectProvider<JavaMailSender> proveedor = mock(ObjectProvider.class);
        when(proveedor.getIfAvailable()).thenReturn(sender);
        servicio = new ConfirmacionCitaServiceImpl(
                new CorreoServiceImpl(proveedor, "no-responder@doctorya.com"), plantilla);
    }

    private ConfirmacionCita cita(String correo, String telefono) {
        return new ConfirmacionCita("Ana Gómez", correo, telefono, "Medicina general",
                "Laura Pérez", LocalDateTime.of(2026, 12, 15, 15, 30));
    }

    // ---------- Plantillas (T-11 y T-14) ----------

    @Test
    void elCorreoIncluyePacienteEspecialidadMedicoFechaYHora() {
        String cuerpo = plantilla.cuerpoCorreo(cita("ana@correo.com", "3001234567"));

        assertTrue(cuerpo.contains("Ana Gómez"));
        assertTrue(cuerpo.contains("Medicina general"));
        assertTrue(cuerpo.contains("Laura Pérez"));
        assertTrue(cuerpo.contains("martes 15 de diciembre de 2026"));
        assertTrue(cuerpo.contains("15:30"));
    }

    @Test
    void elSmsIncluyeLosDatosYCabeEnUnMensaje() {
        String sms = plantilla.textoSms(cita("ana@correo.com", "3001234567"));

        assertTrue(sms.contains("Ana Gómez"));
        assertTrue(sms.contains("Medicina general"));
        assertTrue(sms.contains("Laura Pérez"));
        assertTrue(sms.contains("15/12/2026"));
        assertTrue(sms.contains("15:30"));
        assertTrue(sms.length() <= 160, "El SMS no debe superar 160 caracteres");
    }

    // ---------- Correo (T-12) ----------

    @Test
    void conServidorDeCorreoEnviaElMensajeAlPaciente() {
        String resultado = servicio.enviarCorreo(cita("ana@correo.com", "3001234567"));

        assertEquals(IConfirmacionCitaService.ENVIADO, resultado);
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(captor.capture());
        SimpleMailMessage correo = captor.getValue();
        assertEquals("no-responder@doctorya.com", correo.getFrom());
        assertEquals("ana@correo.com", correo.getTo()[0]);
        assertEquals(plantilla.asuntoCorreo(), correo.getSubject());
        assertTrue(correo.getText().contains("Laura Pérez"));
    }

    @Test
    void sinServidorDeCorreoLaConfirmacionQuedaSimulada() {
        ObjectProvider<JavaMailSender> sinServidor = mock(ObjectProvider.class);
        when(sinServidor.getIfAvailable()).thenReturn(null);
        ConfirmacionCitaServiceImpl local = new ConfirmacionCitaServiceImpl(
                new CorreoServiceImpl(sinServidor, "no-responder@doctorya.com"), plantilla);

        assertEquals(IConfirmacionCitaService.SIMULADO,
                local.enviarCorreo(cita("ana@correo.com", "3001234567")));
    }

    @Test
    void siElServidorFallaNoLanzaErrorYSePuedeReintentar() {
        doThrow(new MailSendException("SMTP caido")).doNothing()
                .when(sender).send(any(SimpleMailMessage.class));
        ConfirmacionCita datos = cita("ana@correo.com", "3001234567");

        assertEquals(IConfirmacionCitaService.NO_ENVIADO, servicio.enviarCorreo(datos));
        assertEquals(IConfirmacionCitaService.ENVIADO, servicio.enviarCorreo(datos));
    }

    @Test
    void sinCorreoRegistradoNoSeEnvia() {
        assertEquals(IConfirmacionCitaService.NO_ENVIADO,
                servicio.enviarCorreo(cita(null, "3001234567")));
        assertEquals(IConfirmacionCitaService.NO_ENVIADO,
                servicio.enviarCorreo(cita("   ", "3001234567")));

        verify(sender, never()).send(any(SimpleMailMessage.class));
    }

    // ---------- SMS simulado (T-13) ----------

    @Test
    void elSmsSeSimulaCuandoHayTelefono() {
        assertEquals(IConfirmacionCitaService.SIMULADO,
                servicio.enviarSms(cita("ana@correo.com", "3001234567")));
    }

    @Test
    void sinTelefonoRegistradoElSmsNoSeEnvia() {
        assertEquals(IConfirmacionCitaService.NO_ENVIADO,
                servicio.enviarSms(cita("ana@correo.com", "")));
        assertEquals(IConfirmacionCitaService.NO_ENVIADO,
                servicio.enviarSms(cita("ana@correo.com", null)));
    }

    // ---------- Ambos canales ----------

    @Test
    void confirmarIntentaAmbosCanalesAunqueElCorreoFalle() {
        doThrow(new MailSendException("SMTP caido"))
                .when(sender).send(any(SimpleMailMessage.class));
        ConfirmacionCitaServiceImpl espia = spy(servicio);
        ConfirmacionCita datos = cita("ana@correo.com", "3001234567");

        espia.confirmar(datos);

        verify(espia).enviarCorreo(datos);
        verify(espia).enviarSms(datos);
    }
}
