package com.doctorya.services.asistencia;

import com.doctorya.dtos.asistencia.AsistenciaRegistradaResponse;
import com.doctorya.dtos.asistencia.CitaDelDiaResponse;
import com.doctorya.dtos.asistencia.HistorialAsistenciaResponse;
import com.doctorya.dtos.asistencia.RegistrarAsistenciaRequest;
import java.time.LocalDate;
import java.util.List;

public interface IAsistenciaService {

    String SIN_REGISTRAR = "SIN_REGISTRAR";

    // Citas del medico en la fecha indicada (hoy si es null), sin las canceladas.
    List<CitaDelDiaResponse> citasDelDia(Long medicoId, LocalDate fecha);

    // Marca la cita como asistida o no asistida. Solo el medico de la cita puede hacerlo.
    AsistenciaRegistradaResponse registrar(Long citaId, Long medicoId, RegistrarAsistenciaRequest request);

    // Citas anteriores del medico con su estado de asistencia, filtrables por fechas y por resultado.
    // Solo personal autorizado: ver AsistenciaServiceImpl.verificarAutorizadoParaConsultar.
    List<HistorialAsistenciaResponse> historial(Long medicoId, Long solicitanteId, LocalDate desde, LocalDate hasta,
                                                String resultado);
}
