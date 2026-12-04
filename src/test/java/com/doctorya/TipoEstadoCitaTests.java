package com.doctorya;

import com.doctorya.entities.EstadoCita;
import com.doctorya.entities.TipoEstadoCita;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// Los ids y nombres del enum deben coincidir con el catalogo estados_cita de las migraciones V7, V9 y V12.
class TipoEstadoCitaTests {

    @Test
    void losIdsCoincidenConElCatalogoDeLasMigraciones() {
        assertThat(TipoEstadoCita.AGENDADA.getId()).isEqualTo(1);
        assertThat(TipoEstadoCita.CANCELADA.getId()).isEqualTo(2);
        assertThat(TipoEstadoCita.ASISTIDA.getId()).isEqualTo(3);
        assertThat(TipoEstadoCita.NO_ASISTIO.getId()).isEqualTo(4);
    }

    @Test
    void losIdsNoSeRepiten() {
        assertThat(Arrays.stream(TipoEstadoCita.values()).map(TipoEstadoCita::getId).distinct().count())
                .isEqualTo(TipoEstadoCita.values().length);
    }

    @Test
    void esCompruebaElEstadoPorNombre() {
        EstadoCita agendada = new EstadoCita();
        agendada.setId(1);
        agendada.setNombre("AGENDADA");

        assertThat(TipoEstadoCita.AGENDADA.es(agendada)).isTrue();
        assertThat(TipoEstadoCita.CANCELADA.es(agendada)).isFalse();
        assertThat(TipoEstadoCita.AGENDADA.es(null)).isFalse();
    }
}
