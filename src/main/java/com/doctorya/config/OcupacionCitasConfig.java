package com.doctorya.config;

import com.doctorya.services.IOcupacionCitas;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

// Implementacion por defecto mientras el modulo de citas (HU01) no exista: no hay citas ocupadas.
// Si se declara otro bean IOcupacionCitas, este deja de crearse.
@Configuration
public class OcupacionCitasConfig {

    @Bean
    @ConditionalOnMissingBean(IOcupacionCitas.class)
    public IOcupacionCitas ocupacionCitasSinModulo() {
        return new IOcupacionCitas() {
            @Override
            public Set<LocalDateTime> iniciosOcupados(Long medicoId, LocalDateTime desde, LocalDateTime hasta) {
                return Set.of();
            }

            @Override
            public boolean hayCitasFuturasEnBloque(Long medicoId, int diaSemana, LocalTime horaInicio,
                                                   LocalTime horaFin, LocalDateTime desde) {
                return false;
            }
        };
    }
}
