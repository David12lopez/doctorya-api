package com.doctorya.services;

import com.doctorya.dtos.GuardarHorarioResponse;
import com.doctorya.dtos.HorarioAtencionRequest;
import com.doctorya.dtos.HorarioAtencionResponse;

import java.util.List;

public interface IHorarioAtencionService {

    GuardarHorarioResponse crear(Long medicoId, HorarioAtencionRequest request);

    List<HorarioAtencionResponse> listar(Long medicoId);

    GuardarHorarioResponse actualizar(Long medicoId, Long horarioId, HorarioAtencionRequest request);

    void eliminar(Long medicoId, Long horarioId);
}
