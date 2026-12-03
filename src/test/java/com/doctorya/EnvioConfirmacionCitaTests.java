package com.doctorya;

import com.doctorya.dtos.ConfirmacionCita;
import com.doctorya.services.CitaAgendada;
import com.doctorya.services.IConfirmacionCitaService;
import com.doctorya.services.impl.EnvioConfirmacionCita;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// HU01 + HU03: la cita agendada dispara la confirmacion al paciente.
class EnvioConfirmacionCitaTests {

    private final IConfirmacionCitaService servicio = mock(IConfirmacionCitaService.class);
    private final EnvioConfirmacionCita envio = new EnvioConfirmacionCita(servicio);
    private final LocalDateTime inicio = LocalDateTime.of(2030, 5, 20, 9, 30);
    private final CitaAgendada cita = new CitaAgendada(5L, "Ana Gómez", "ana@correo.com", "3001234567",
            "Laura Pérez", "Cardiología", inicio, 30);

    @Test
    void laCitaAgendadaSeConfirmaConTodosLosDatos() {
        envio.confirmar(cita);

        ArgumentCaptor<ConfirmacionCita> datos = ArgumentCaptor.forClass(ConfirmacionCita.class);
        verify(servicio).confirmar(datos.capture());
        assertThat(datos.getValue()).isEqualTo(new ConfirmacionCita("Ana Gómez", "ana@correo.com",
                "3001234567", "Cardiología", "Laura Pérez", inicio));
    }

    @Test
    void unFalloAlConfirmarNoSePropagaNiDeshaceLaCita() {
        doThrow(new IllegalStateException("sin red")).when(servicio).confirmar(any());

        assertThatCode(() -> envio.confirmar(cita)).doesNotThrowAnyException();
    }
}
