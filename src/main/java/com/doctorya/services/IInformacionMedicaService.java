package com.doctorya.services;

import com.doctorya.dtos.ActualizarRegistroMedicoRequest;
import com.doctorya.dtos.GuardarRegistroMedicoResponse;
import com.doctorya.dtos.RegistroMedicoRequest;
import com.doctorya.dtos.RegistroMedicoResponse;

import java.util.List;

// Informacion medica de los pacientes (HU09). Cada operacion exige un medico con el permiso correspondiente.
public interface IInformacionMedicaService {

    GuardarRegistroMedicoResponse registrar(Integer pacienteId, RegistroMedicoRequest request, Long medicoId);

    // Registros vigentes del paciente.
    List<RegistroMedicoResponse> consultar(Integer pacienteId, Long medicoId);

    // Crea una version nueva del registro; la anterior queda en el historial.
    GuardarRegistroMedicoResponse actualizar(Integer pacienteId, Long registroId,
                                             ActualizarRegistroMedicoRequest request, Long medicoId);

    // Todas las versiones de un registro, de la mas antigua a la mas reciente.
    List<RegistroMedicoResponse> historial(Integer pacienteId, Long registroId, Long medicoId);
}
