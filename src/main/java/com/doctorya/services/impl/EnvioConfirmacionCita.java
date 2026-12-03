package com.doctorya.services.impl;

import com.doctorya.dtos.ConfirmacionCita;
import com.doctorya.services.CitaAgendada;
import com.doctorya.services.IConfirmacionCitaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Confirma la cita al paciente (correo y SMS) cuando la reserva queda guardada. Une la HU01 (agendar)
// con la HU03 (confirmar): una reserva rechazada o revertida no genera ninguna confirmacion, y un
// fallo al notificar nunca deshace la cita.
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvioConfirmacionCita {

    private final IConfirmacionCitaService confirmacionService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void confirmar(CitaAgendada cita) {
        try {
            confirmacionService.confirmar(new ConfirmacionCita(cita.nombrePaciente(), cita.correo(),
                    cita.telefono(), cita.especialidad(), cita.medico(), cita.inicio()));
        } catch (RuntimeException e) {
            log.error("No se pudo confirmar la cita {}", cita.citaId(), e);
        }
    }
}
