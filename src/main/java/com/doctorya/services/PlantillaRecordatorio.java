package com.doctorya.services;

import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Arma el texto del recordatorio de cita para correo y SMS (HU04, criterios 4 y 8).
@Component
public class PlantillaRecordatorio {

    private static final Locale ES = Locale.of("es", "CO");
    private static final DateTimeFormatter FECHA_LARGA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public String asuntoCorreo() {
        return "Recordatorio: tienes una cita médica próxima en DoctorYa";
    }

    public String cuerpoCorreo(DatosRecordatorio d) {
        return """
                Hola %s,

                Te recordamos que tienes una cita médica próxima en DoctorYa:

                Fecha: %s
                Hora: %s
                Especialidad: %s
                Médico: %s

                Si no puedes asistir, cancela tu cita con anticipación para que otro paciente pueda usar el espacio.

                DoctorYa
                """.formatted(
                d.nombrePaciente(),
                d.fechaHora().format(FECHA_LARGA),
                d.fechaHora().format(HORA),
                d.especialidad(),
                d.nombreMedico());
    }

    public String textoSms(DatosRecordatorio d) {
        return "DoctorYa: recordatorio de tu cita de %s con %s el %s a las %s."
                .formatted(
                        d.especialidad(),
                        d.nombreMedico(),
                        d.fechaHora().format(FECHA_CORTA),
                        d.fechaHora().format(HORA));
    }
}
