package com.doctorya.services;

import java.time.LocalDateTime;

public record CitaAgendada(Long citaId, String nombrePaciente, String correo, String telefono, String medico,
        String especialidad, LocalDateTime inicio, int duracionMin) {}
