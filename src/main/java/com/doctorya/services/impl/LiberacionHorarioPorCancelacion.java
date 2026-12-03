package com.doctorya.services.impl;

import com.doctorya.dtos.HorarioLiberadoRequest;
import com.doctorya.services.CitaCancelada;
import com.doctorya.services.IListaEsperaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Une la HU04 (cancelar) con la HU06 (lista de espera): cuando una cita se cancela y el cambio ya esta
// guardado, el horario liberado se ofrece al primer paciente en espera. Si la lista no puede usarlo
// (por ejemplo el medico no atiende esa especialidad) solo se registra en el log: la cancelacion no se deshace.
@Slf4j
@Component
@RequiredArgsConstructor
public class LiberacionHorarioPorCancelacion {

    private final IListaEsperaService listaEsperaService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void liberar(CitaCancelada cita) {
        HorarioLiberadoRequest horario = new HorarioLiberadoRequest();
        horario.setMedicoId(cita.medicoId());
        horario.setEspecialidadId(cita.especialidadId());
        horario.setFechaHora(cita.inicio());
        try {
            listaEsperaService.registrarHorarioLiberado(horario);
        } catch (RuntimeException e) {
            log.warn("El horario de la cita cancelada {} no se ofreció a la lista de espera: {}",
                    cita.citaId(), e.getMessage());
        }
    }
}
