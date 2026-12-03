package com.doctorya.services;

import com.doctorya.dtos.ActualizarMedicoRequest;
import com.doctorya.dtos.CrearMedicoRequest;
import com.doctorya.dtos.CrearMedicoResponse;
import com.doctorya.dtos.MedicoResponse;
import java.util.List;

public interface IMedicoService {

    CrearMedicoResponse crear(CrearMedicoRequest request);

    List<MedicoResponse> listar();

    MedicoResponse consultarPorId(Long id);

    // PUT reemplaza los datos editables. La formacion puede quedar sin informacion.
    MedicoResponse actualizar(Long id, CrearMedicoRequest request);

    MedicoResponse actualizarParcial(Long id, ActualizarMedicoRequest cambios);

    void eliminar(Long id);

    void reactivar(Long id);
}
