package com.doctorya;

import com.doctorya.entities.OfertaListaEspera;
import com.doctorya.repositories.IOfertaListaEsperaRepository;
import com.doctorya.services.INotificacionService;
import com.doctorya.services.OfertaListaEsperaCreada;
import com.doctorya.services.impl.EnvioOfertaListaEspera;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// El aviso de la lista de espera (HU06) se envia al terminar la transaccion y no la afecta si falla.
class EnvioOfertaListaEsperaTests {

    private final IOfertaListaEsperaRepository repositorio = mock(IOfertaListaEsperaRepository.class);
    private final INotificacionService notificacion = mock(INotificacionService.class);
    private final EnvioOfertaListaEspera envio = new EnvioOfertaListaEspera(repositorio, notificacion);

    private OfertaListaEspera oferta(String canal) {
        OfertaListaEspera oferta = new OfertaListaEspera();
        oferta.setCanalNotificacion(canal);
        return oferta;
    }

    @Test
    void enviaElAvisoDeLaOfertaGuardada() {
        OfertaListaEspera oferta = oferta("EMAIL");
        when(repositorio.findById(7L)).thenReturn(Optional.of(oferta));
        when(notificacion.notificarHorarioDisponible(oferta)).thenReturn("EMAIL");

        envio.enviar(new OfertaListaEsperaCreada(7L));

        verify(notificacion).notificarHorarioDisponible(oferta);
        verify(repositorio, never()).save(any());
    }

    @Test
    void siElCorreoFallaQuedaRegistradoElCanalReal() {
        OfertaListaEspera oferta = oferta("EMAIL");
        when(repositorio.findById(7L)).thenReturn(Optional.of(oferta));
        when(notificacion.notificarHorarioDisponible(oferta)).thenReturn("SIMULADA");

        envio.enviar(new OfertaListaEsperaCreada(7L));

        assertThat(oferta.getCanalNotificacion()).isEqualTo("SIMULADA");
        verify(repositorio).save(oferta);
    }

    @Test
    void unErrorInesperadoNoSePropaga() {
        OfertaListaEspera oferta = oferta("EMAIL");
        when(repositorio.findById(7L)).thenReturn(Optional.of(oferta));
        when(notificacion.notificarHorarioDisponible(oferta)).thenThrow(new IllegalStateException("sin red"));

        assertThatCode(() -> envio.enviar(new OfertaListaEsperaCreada(7L))).doesNotThrowAnyException();
    }

    @Test
    void siLaOfertaYaNoExisteNoHaceNada() {
        when(repositorio.findById(9L)).thenReturn(Optional.empty());

        envio.enviar(new OfertaListaEsperaCreada(9L));

        verify(notificacion, never()).notificarHorarioDisponible(any());
    }
}
