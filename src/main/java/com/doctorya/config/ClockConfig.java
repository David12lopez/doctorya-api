package com.doctorya.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

// Reloj inyectable: el codigo pide la hora a este bean en lugar de llamar a LocalDateTime.now(),
// y las pruebas pueden reemplazarlo por un reloj fijo.
@Configuration
public class ClockConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
