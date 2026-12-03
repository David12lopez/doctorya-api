package com.doctorya.services;

import com.doctorya.dtos.ActualizarPerfilRequest;
import com.doctorya.dtos.PerfilActualizadoResponse;
import com.doctorya.dtos.PerfilPacienteResponse;

// HU08 - Editar informacion del perfil del paciente.
// usuarioId es el paciente que hace la solicitud; solo puede ver y editar su propio perfil.
public interface IPerfilPacienteService {

    PerfilPacienteResponse consultar(Integer pacienteId, Integer usuarioId);

    PerfilActualizadoResponse actualizar(Integer pacienteId, Integer usuarioId,
                                         ActualizarPerfilRequest request);
}
