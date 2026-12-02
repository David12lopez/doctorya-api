package com.doctorya.services;

import com.doctorya.dtos.DisponibilidadResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public interface IDisponibilidadService {

    // Espacios libres entre dos fechas (maximo 31 dias). Se debe indicar la especialidad, el medico o ambos.
    DisponibilidadResponse consultar(Integer especialidadId, Long medicoId, LocalDate desde, LocalDate hasta);

    // Lo usa el agendamiento (HU01): el medico tiene la especialidad y la hora cae en un espacio
    // valido de uno de sus bloques de atencion. No revisa si ya hay una cita en ese espacio.
    boolean esHorarioHabilitado(Long medicoId, Integer especialidadId, LocalDateTime inicio);

    // Duracion de la cita (en minutos) si la hora cae en un espacio valido del medico; vacio si no.
    Optional<Integer> duracionDelEspacio(Long medicoId, LocalDateTime inicio);
}
