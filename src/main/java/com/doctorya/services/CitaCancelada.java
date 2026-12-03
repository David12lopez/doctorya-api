package com.doctorya.services;

import java.time.LocalDateTime;

// Se publica al cancelar una cita: el horario del medico queda libre (lo recoge la lista de espera, HU06).
public record CitaCancelada(Long citaId, Long medicoId, Integer especialidadId, LocalDateTime inicio) {}
