package com.doctorya.services;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

// Lo que HU11 necesita saber del modulo de citas (HU01). Mientras ese modulo no exista, la
// implementacion por defecto (ver OcupacionCitasConfig) indica que no hay citas ocupadas.
// Cuando exista la tabla de citas, se reemplaza declarando un bean que implemente esta interfaz.
public interface IOcupacionCitas {

    // Horas de inicio de las citas activas del medico entre dos instantes (desde incluido, hasta excluido).
    Set<LocalDateTime> iniciosOcupados(Long medicoId, LocalDateTime desde, LocalDateTime hasta);

    // Indica si el medico tiene citas activas futuras que caigan dentro de un bloque semanal.
    boolean hayCitasFuturasEnBloque(Long medicoId, int diaSemana, LocalTime horaInicio,
                                    LocalTime horaFin, LocalDateTime desde);
}
