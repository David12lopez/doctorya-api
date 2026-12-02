package com.doctorya.services;

import com.doctorya.dtos.EspecialidadResponse;
import com.doctorya.dtos.EspecialidadesMedicoRequest;
import com.doctorya.dtos.EspecialidadesMedicoResponse;
import com.doctorya.dtos.MedicoResponse;

import java.util.List;

public interface IMedicoEspecialidadService {

    // Reemplaza las especialidades del medico por las indicadas.
    EspecialidadesMedicoResponse asignar(Long medicoId, EspecialidadesMedicoRequest request);

    List<EspecialidadResponse> consultar(Long medicoId);

    // Medicos que tienen la especialidad (HU01 y HU02, criterio 3).
    List<MedicoResponse> medicosPorEspecialidad(Integer especialidadId);
}
