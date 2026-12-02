package com.doctorya.service;

import com.doctorya.dto.ActualizarMedicoRequest;
import com.doctorya.dto.CrearMedicoRequest;
import com.doctorya.dto.CrearMedicoResponse;
import com.doctorya.dto.MedicoResponse;
import java.util.List;

public interface IMedicoService {

    CrearMedicoResponse crear(CrearMedicoRequest request);

    List<MedicoResponse> listar();

    MedicoResponse consultarPorId(Long id);

    // PUT reemplaza los datos editables. La formacion puede quedar sin informacion.
    MedicoResponse actualizar(Long id, CrearMedicoRequest request);

    MedicoResponse actualizarParcial(Long id, ActualizarMedicoRequest cambios);

    void eliminar(Long id);
}
