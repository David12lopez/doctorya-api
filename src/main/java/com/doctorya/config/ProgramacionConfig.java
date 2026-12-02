package com.doctorya.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Habilita las tareas programadas (vencimiento de ofertas de la lista de espera).
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}
