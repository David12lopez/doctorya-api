package com.doctorya;

import com.doctorya.services.CitaCancelada;
import com.doctorya.services.IListaEsperaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

// Comprueba el cableado real de Spring: el horario solo se ofrece cuando la cancelacion se confirma (commit).
@SpringBootTest
class LiberacionHorarioIntegracionTests {

    @Autowired private ApplicationEventPublisher eventos;
    @Autowired private TransactionTemplate transaccion;
    @MockitoBean private IListaEsperaService listaEspera;

    private final CitaCancelada cita = new CitaCancelada(5L, 7L, 2, LocalDateTime.now().plusDays(3));

    @Test
    void ofreceElHorarioSoloDespuesDelCommit() {
        transaccion.executeWithoutResult(estado -> {
            eventos.publishEvent(cita);
            // Dentro de la transaccion todavia no se ofrece.
            verifyNoInteractions(listaEspera);
        });

        verify(listaEspera).registrarHorarioLiberado(any());
    }

    @Test
    void siLaTransaccionSeRevierteNoSeOfreceNada() {
        transaccion.executeWithoutResult(estado -> {
            eventos.publishEvent(cita);
            estado.setRollbackOnly();
        });

        verify(listaEspera, never()).registrarHorarioLiberado(any());
    }
}
