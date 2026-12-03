package com.doctorya.services.impl;

import com.doctorya.services.INotificacionService;
import com.doctorya.entities.HorarioLiberado;
import com.doctorya.entities.OfertaListaEspera;
import com.doctorya.entities.Paciente;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

// Avisa al paciente que hay un horario disponible (criterios 6 y 7).
// Si hay servidor de correo configurado (spring.mail.host) envia un email;
// si no, deja el mensaje en el log para poder probar en local.
@Slf4j
@Service
public class NotificacionServiceImpl implements INotificacionService {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String urlBase;
    private final String remitente;

    public NotificacionServiceImpl(ObjectProvider<JavaMailSender> mailSender,
                               @Value("${listaespera.url-base:http://localhost:8081}") String urlBase,
                               @Value("${listaespera.correo-remitente:no-responder@doctorya.com}") String remitente) {
        this.mailSender = mailSender;
        this.urlBase = urlBase;
        this.remitente = remitente;
    }

    @Override
    public String canalPrevisto() {
        return mailSender.getIfAvailable() != null ? CANAL_EMAIL : CANAL_SIMULADA;
    }

    // Devuelve el canal usado para dejarlo registrado en la oferta.
    @Override
    public String notificarHorarioDisponible(OfertaListaEspera oferta) {
        Paciente paciente = oferta.getSolicitud().getPaciente();
        String asunto = "DoctorYa: hay una cita disponible para usted";
        String cuerpo = construirMensaje(oferta);

        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender != null) {
            try {
                SimpleMailMessage correo = new SimpleMailMessage();
                correo.setFrom(remitente);
                correo.setTo(paciente.getEmail());
                correo.setSubject(asunto);
                correo.setText(cuerpo);
                sender.send(correo);
                return CANAL_EMAIL;
            } catch (RuntimeException e) {
                // Un fallo del correo no debe impedir que la oferta quede registrada.
                log.error("No se pudo enviar el correo de la oferta {}", oferta.getId(), e);
            }
        }
        log.info("Notificacion (simulada) para {}:\n{}", paciente.getEmail(), cuerpo);
        return CANAL_SIMULADA;
    }

    // Texto con la informacion del horario y las instrucciones para confirmar (criterio 7).
    @Override
    public String construirMensaje(OfertaListaEspera oferta) {
        HorarioLiberado horario = oferta.getHorario();
        Paciente paciente = oferta.getSolicitud().getPaciente();
        String rutaOferta = urlBase + "/api/listas-espera/ofertas/" + oferta.getId();
        return """
                Hola %s,

                Se liberó un espacio en la lista de espera en la que está inscrito:

                - Especialidad: %s
                - Médico: %s %s
                - Fecha y hora: %s

                Para confirmar la cita responda antes del %s:
                - Aceptar: enviar POST a %s/aceptar
                - Rechazar: enviar POST a %s/rechazar

                Si no responde a tiempo, el horario se ofrecerá al siguiente paciente
                y usted seguirá en la lista de espera.

                DoctorYa
                """.formatted(
                paciente.getNombres(),
                horario.getEspecialidad().getNombre(),
                horario.getMedico().getNombres(), horario.getMedico().getApellidos(),
                horario.getFechaHora().format(FORMATO),
                oferta.getFechaLimite().format(FORMATO),
                rutaOferta, rutaOferta);
    }
}
