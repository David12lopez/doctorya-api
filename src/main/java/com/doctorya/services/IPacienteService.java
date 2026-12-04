package com.doctorya.services;

import com.doctorya.dtos.PacienteParcialRequest;
import com.doctorya.dtos.PacienteRequest;
import com.doctorya.dtos.PacienteResponse;

import java.util.List;

public interface IPacienteService {

    List<PacienteResponse> findAll();

    PacienteResponse findById(Integer id);

    PacienteResponse save(PacienteRequest paciente);

    PacienteResponse update(Integer id, PacienteRequest paciente);

    PacienteResponse patch(Integer id, PacienteParcialRequest cambios);

    // Baja logica: conserva el historico del paciente.
    void deleteById(Integer id);

    // Vuelve a activar a un paciente dado de baja.
    PacienteResponse reactivar(Integer id);
}
