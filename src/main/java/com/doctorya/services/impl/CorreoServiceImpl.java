package com.doctorya.services.impl;

import com.doctorya.services.ICorreoService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

// Si hay servidor de correo configurado (spring.mail.host) envia el correo; si no, quien llama
// deja el mensaje en el log para poder probar en local.
@Service
public class CorreoServiceImpl implements ICorreoService {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remitente;

    public CorreoServiceImpl(ObjectProvider<JavaMailSender> mailSender,
                             @Value("${correo.remitente:no-responder@doctorya.com}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
    }

    @Override
    public boolean estaConfigurado() {
        return mailSender.getIfAvailable() != null;
    }

    @Override
    public void enviar(String destino, String asunto, String cuerpo) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            throw new IllegalStateException("No hay servidor de correo configurado");
        }
        SimpleMailMessage correo = new SimpleMailMessage();
        correo.setFrom(remitente);
        correo.setTo(destino);
        correo.setSubject(asunto);
        correo.setText(cuerpo);
        sender.send(correo);
    }
}
