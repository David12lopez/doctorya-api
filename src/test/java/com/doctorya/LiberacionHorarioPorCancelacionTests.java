package com.doctorya;

import com.doctorya.dtos.HorarioLiberadoRequest;
import com.doctorya.services.CitaCancelada;
import com.doctorya.services.IListaEsperaService;
import com.doctorya.services.impl.LiberacionHorarioPorCancelacion;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// HU04 + HU06: una cita cancelada libera su horario para la lista de espera.
class LiberacionHorarioPorCancelacionTests {

    private final IListaEsperaService listaEspera = mock(IListaEsperaService.class);
    private final LiberacionHorarioPorCancelacion liberacion = new LiberacionHorarioPorCancelacion(listaEspera);
    private final LocalDateTime inicio = LocalDateTime.of(2030, 5, 20, 9, 30);
    private final CitaCancelada cita = new CitaCancelada(5L, 7L, 2, inicio);

    @Test
    void elHorarioDeLaCitaCanceladaSeOfreceALaListaDeEspera() {
        liberacion.liberar(cita);

        ArgumentCaptor<HorarioLiberadoRequest> pedido = ArgumentCaptor.forClass(HorarioLiberadoRequest.class);
        verify(listaEspera).registrarHorarioLiberado(pedido.capture());
        assertThat(pedido.getValue().getMedicoId()).isEqualTo(7L);
        assertThat(pedido.getValue().getEspecialidadId()).isEqualTo(2);
        assertThat(pedido.getValue().getFechaHora()).isEqualTo(inicio);
    }

    @Test
    void siLaListaNoPuedeUsarElHorarioLaCancelacionNoSeDeshace() {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "El horario ya fue registrado"))
                .when(listaEspera).registrarHorarioLiberado(any());

        assertThatCode(() -> liberacion.liberar(cita)).doesNotThrowAnyException();
    }
}
