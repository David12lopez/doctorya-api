package com.doctorya.services.impl;

import com.doctorya.entity.Paciente;
import com.doctorya.repository.IPacienteRepository;
import com.doctorya.services.IPacienteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements IPacienteService {

    private final IPacienteRepository pacienteRepository;

    @Override
    public List<Paciente> findAll() {
        return pacienteRepository.findAll();
    }

    @Override
    public Paciente findById(Integer id) {
        return pacienteRepository.findById(id).orElse(null);
    }

    @Override
    public Paciente save(Paciente paciente) {
        if (pacienteRepository.existsByDocumento(paciente.getDocumento())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un paciente con ese documento");
        }
        if (pacienteRepository.existsByEmail(paciente.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un paciente con ese email");
        }
        return pacienteRepository.save(paciente);
    }

    @Override
    public Paciente update(Integer id, Paciente paciente) {
        Paciente pacienteDb = findById(id);
        if (pacienteDb == null) {
            return null;
        }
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
        if (pacienteDb == null) {
            return null;
        }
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
        return pacienteRepository.save(pacienteDb);
    }

    @Override
    public void deleteById(Integer id) {
        pacienteRepository.deleteById(id);
    }
}
