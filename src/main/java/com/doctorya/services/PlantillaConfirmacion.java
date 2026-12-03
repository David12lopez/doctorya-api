package com.doctorya.services;

import com.doctorya.dtos.ConfirmacionCita;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Arma el texto de la confirmacion de cita para correo y SMS.
@Component
public class PlantillaConfirmacion {

    private static final Locale ES = Locale.of("es", "CO");
    private static final DateTimeFormatter FECHA_LARGA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter FECHA_CORTA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    public String asuntoCorreo() {
        return "Confirmación de tu cita médica en DoctorYa";
    }

    public String cuerpoCorreo(ConfirmacionCita c) {
        return """
                Hola %s,

                Tu cita médica fue agendada correctamente. Estos son los detalles:

                Especialidad: %s
                Médico: %s
                Fecha: %s
                Hora: %s

                Gracias por confiar en DoctorYa.
                """.formatted(
                c.nombrePaciente(),
                c.especialidad(),
                c.nombreMedico(),
                c.fechaHora().format(FECHA_LARGA),
                c.fechaHora().format(HORA));
    }

    public String textoSms(ConfirmacionCita c) {
        return "DoctorYa: %s, tu cita de %s con %s fue confirmada para el %s a las %s."
                .formatted(
                        c.nombrePaciente(),
                        c.especialidad(),
                        c.nombreMedico(),
                        c.fechaHora().format(FECHA_CORTA),
                        c.fechaHora().format(HORA));
    }
}
