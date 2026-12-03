package com.doctorya.services;

import java.time.LocalDateTime;

public record CitaAgendada(Long citaId, String correo, String medico, String especialidad,
        LocalDateTime inicio, int duracionMin) {}
