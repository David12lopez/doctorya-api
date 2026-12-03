package com.doctorya;

import com.doctorya.services.impl.CorreoServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Servicio unico de correo: lo usan HU03, HU04 y HU06.
@SuppressWarnings("unchecked")
class CorreoServiceTests {

    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final ObjectProvider<JavaMailSender> proveedor = mock(ObjectProvider.class);

    @Test
    void enviaElCorreoConElRemitenteConfigurado() {
        when(proveedor.getIfAvailable()).thenReturn(sender);
        CorreoServiceImpl correo = new CorreoServiceImpl(proveedor, "no-responder@doctorya.com");

        assertTrue(correo.estaConfigurado());
        correo.enviar("ana@correo.com", "Asunto", "Cuerpo");

        ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(enviado.capture());
        assertEquals("no-responder@doctorya.com", enviado.getValue().getFrom());
        assertEquals("ana@correo.com", enviado.getValue().getTo()[0]);
        assertEquals("Asunto", enviado.getValue().getSubject());
        assertEquals("Cuerpo", enviado.getValue().getText());
    }

    @Test
    void sinServidorNoEstaConfiguradoYNoPuedeEnviar() {
        when(proveedor.getIfAvailable()).thenReturn(null);
        CorreoServiceImpl correo = new CorreoServiceImpl(proveedor, "no-responder@doctorya.com");

        assertFalse(correo.estaConfigurado());
        assertThrows(IllegalStateException.class, () -> correo.enviar("ana@correo.com", "Asunto", "Cuerpo"));
    }

    @Test
    void siElServidorFallaElErrorLlegaAQuienLlama() {
        when(proveedor.getIfAvailable()).thenReturn(sender);
        doThrow(new MailSendException("SMTP caido")).when(sender).send(any(SimpleMailMessage.class));
        CorreoServiceImpl correo = new CorreoServiceImpl(proveedor, "no-responder@doctorya.com");

        assertThrows(MailSendException.class, () -> correo.enviar("ana@correo.com", "Asunto", "Cuerpo"));
    }
}
