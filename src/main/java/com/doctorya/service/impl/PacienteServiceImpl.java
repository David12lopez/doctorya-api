package com.doctorya.service.impl;

import com.doctorya.entity.Paciente;
import com.doctorya.repository.IPacienteRepository;
import com.doctorya.service.IPacienteService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements IPacienteService {

    private final IPacienteRepository pacienteRepository;
    private final Validator validator;

    @Override
    public List<Paciente> findAll() {
        return pacienteRepository.findAll();
    }

    @Override
    public Paciente findById(Integer id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Paciente no encontrado"));
    }

    @Override
    public Paciente save(Paciente paciente) {
        paciente.setId(null);
        validarDuplicados(paciente.getDocumento(), paciente.getEmail(), null);
        return pacienteRepository.save(paciente);
    }

    @Override
    public Paciente update(Integer id, Paciente paciente) {
        Paciente pacienteDb = findById(id);
        validarDuplicados(paciente.getDocumento(), paciente.getEmail(), id);
        pacienteDb.setNombres(paciente.getNombres());
        pacienteDb.setApellidos(paciente.getApellidos());
        pacienteDb.setDocumento(paciente.getDocumento());
        pacienteDb.setFechaNacimiento(paciente.getFechaNacimiento());
        pacienteDb.setTelefono(paciente.getTelefono());
        pacienteDb.setEmail(paciente.getEmail());
        pacienteDb.setDireccion(paciente.getDireccion());
        return pacienteRepository.save(pacienteDb);
    }

    @Override
    public Paciente patch(Integer id, Paciente paciente) {
        Paciente pacienteDb = findById(id);
        if (paciente.getNombres() != null) {
            pacienteDb.setNombres(paciente.getNombres());
        }
        if (paciente.getApellidos() != null) {
            pacienteDb.setApellidos(paciente.getApellidos());
        }
        if (paciente.getDocumento() != null) {
            pacienteDb.setDocumento(paciente.getDocumento());
        }
        if (paciente.getFechaNacimiento() != null) {
            pacienteDb.setFechaNacimiento(paciente.getFechaNacimiento());
        }
        if (paciente.getTelefono() != null) {
            pacienteDb.setTelefono(paciente.getTelefono());
        }
        if (paciente.getEmail() != null) {
            pacienteDb.setEmail(paciente.getEmail());
        }
        if (paciente.getDireccion() != null) {
            pacienteDb.setDireccion(paciente.getDireccion());
        }
        validarPaciente(pacienteDb);
        validarDuplicados(pacienteDb.getDocumento(), pacienteDb.getEmail(), id);
        return pacienteRepository.save(pacienteDb);
    }

    @Override
    public void deleteById(Integer id) {
        findById(id);
        pacienteRepository.deleteById(id);
    }

    // Valida el paciente completo, ya con los cambios del PATCH aplicados.
    private void validarPaciente(Paciente paciente) {
        Set<ConstraintViolation<Paciente>> violaciones = validator.validate(paciente);
        if (!violaciones.isEmpty()) {
            String mensaje = violaciones.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining("; "));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
    }

    // idActual es null al crear; al editar excluye al propio paciente.
    private void validarDuplicados(String documento, String email, Integer idActual) {
        boolean documentoExiste = idActual == null
                ? pacienteRepository.existsByDocumento(documento)
                : pacienteRepository.existsByDocumentoAndIdNot(documento, idActual);
        if (documentoExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ya existe un paciente con ese documento");
        }

        boolean emailExiste = idActual == null
                ? pacienteRepository.existsByEmail(email)
                : pacienteRepository.existsByEmailAndIdNot(email, idActual);
        if (emailExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ya existe un paciente con ese email");
        }
    }
}

