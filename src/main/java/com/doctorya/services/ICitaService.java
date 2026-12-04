package com.doctorya.services;
import com.doctorya.dtos.CitaResponse;
import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.dtos.CrearCitaResponse;

import java.time.LocalDateTime;
public interface ICitaService {
    CrearCitaResponse crearCita(CrearCitaRequest request);
    CitaResponse consultar(Long citaId);

    // true si el medico ya tiene una cita activa que empieza a esa hora.
    boolean horarioOcupado(Long medicoId, LocalDateTime inicio);
}
