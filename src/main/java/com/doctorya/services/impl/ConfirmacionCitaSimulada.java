package com.doctorya.services.impl;

import com.doctorya.services.CitaAgendada;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class ConfirmacionCitaSimulada {
    // Se confirma después del commit: una reserva rechazada no genera notificación.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void confirmar(CitaAgendada cita) {
        log.info("NOTIFICACION SIMULADA | Cita {} | Correo: {} | Médico: {} | Especialidad: {} | Inicio: {} | Duración: {} min",
                cita.citaId(), cita.correo(), cita.medico(), cita.especialidad(), cita.inicio(), cita.duracionMin());
    }
}
