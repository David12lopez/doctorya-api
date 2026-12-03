package com.doctorya.services.impl;

import com.doctorya.dtos.ActualizarPerfilRequest;
import com.doctorya.dtos.PerfilActualizadoResponse;
import com.doctorya.dtos.PerfilPacienteResponse;
import com.doctorya.entities.Paciente;
import com.doctorya.mappers.PerfilPacienteMapper;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.services.IPerfilPacienteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// HU08 - Editar informacion del perfil del paciente.
@Service
@RequiredArgsConstructor
public class PerfilPacienteServiceImpl implements IPerfilPacienteService {

    static final String PERFIL_ACTUALIZADO = "La información del perfil fue actualizada exitosamente";
    static final String SIN_CAMBIOS = "No hay cambios para guardar; el perfil se mantiene igual";

    private final IPacienteRepository pacienteRepository;
    private final PerfilPacienteMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PerfilPacienteResponse consultar(Integer pacienteId, Integer usuarioId) {
        return mapper.aRespuesta(buscarPerfilPropio(pacienteId, usuarioId));
    }

    // Criterios 3 a 8 y 10: valida, guarda y devuelve el perfil ya actualizado.
    @Override
    @Transactional
    public PerfilActualizadoResponse actualizar(Integer pacienteId, Integer usuarioId,
                                                ActualizarPerfilRequest request) {
        Paciente paciente = buscarPerfilPropio(pacienteId, usuarioId);

        String nombres = request.getNombres().trim();
        String apellidos = request.getApellidos().trim();
        String email = request.getEmail().trim();
        String telefono = request.getTelefono().trim();
        String direccion = normalizarOpcional(request.getDireccion());

        validarEmailDisponible(email, pacienteId);

        List<String> cambios = new ArrayList<>();
        if (!nombres.equals(paciente.getNombres())) {
            paciente.setNombres(nombres);
            cambios.add("nombres");
        }
        if (!apellidos.equals(paciente.getApellidos())) {
            paciente.setApellidos(apellidos);
            cambios.add("apellidos");
        }
        if (!email.equals(paciente.getEmail())) {
            paciente.setEmail(email);
            cambios.add("email");
        }
        if (!telefono.equals(paciente.getTelefono())) {
            paciente.setTelefono(telefono);
            cambios.add("telefono");
        }
        if (!Objects.equals(direccion, paciente.getDireccion())) {
            paciente.setDireccion(direccion);
            cambios.add("direccion");
        }

        if (cambios.isEmpty()) {
            return new PerfilActualizadoResponse(SIN_CAMBIOS, cambios, mapper.aRespuesta(paciente));
        }
        // saveAndFlush: si la base rechaza el cambio (por ejemplo un email repetido en una
        // solicitud simultanea) el error sale aqui y lo atiende ApiExceptionHandler.
        Paciente guardado = pacienteRepository.saveAndFlush(paciente);
        return new PerfilActualizadoResponse(PERFIL_ACTUALIZADO, cambios, mapper.aRespuesta(guardado));
    }

    // Criterio 9: solo el paciente autenticado puede ver o modificar su propio perfil.
    // Mientras no exista autenticacion, el paciente se identifica con el encabezado X-Paciente-Id
    // (el mismo enfoque provisional que usa HU12 con X-Administrador-Id).
    private Paciente buscarPerfilPropio(Integer pacienteId, Integer usuarioId) {
        if (usuarioId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Debe identificarse para consultar o modificar el perfil (encabezado X-Paciente-Id)");
        }
        if (!usuarioId.equals(pacienteId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo el titular puede consultar o modificar este perfil");
        }
        return pacienteRepository.findByIdAndActivoTrue(pacienteId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Paciente no encontrado"));
    }

    // Criterio 6: el nuevo email no puede pertenecer a otro paciente (activo o dado de baja).
    private void validarEmailDisponible(String email, Integer pacienteId) {
        pacienteRepository.findByEmail(email)
                .filter(otro -> !otro.getId().equals(pacienteId))
                .ifPresent(otro -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "El email ya está registrado por otro paciente; ingrese un email diferente");
                });
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
