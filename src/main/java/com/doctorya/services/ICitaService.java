package com.doctorya.services;
import com.doctorya.dtos.*;
public interface ICitaService {
    CrearCitaResponse crearCita(CrearCitaRequest request);
    CitaResponse consultar(Long citaId);
}
