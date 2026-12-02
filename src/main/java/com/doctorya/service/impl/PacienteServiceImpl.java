package com.doctorya.service.impl;

import com.doctorya.entity.Paciente;
import com.doctorya.entity.TipoDocumento;
import com.doctorya.repository.IPacienteRepository;
import com.doctorya.repository.TipoDocumentoRepository;
import com.doctorya.service.IPacienteService;
import com.doctorya.service.ListaEsperaService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements IPacienteService {

    private final IPacienteRepository pacienteRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;
    private final ListaEsperaService listaEsperaService;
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
        paciente.setTipoDocumento(buscarTipoDocumento(paciente.getTipoDocumento()));
        validarDuplicados(paciente.getTipoDocumento().getId(),
                paciente.getDocumento(), paciente.getEmail(), null);
        return pacienteRepository.save(paciente);
    }

    @Override
    public Paciente update(Integer id, Paciente paciente) {
        Paciente pacienteDb = findById(id);
        TipoDocumento tipo = buscarTipoDocumento(paciente.getTipoDocumento());
        validarDuplicados(tipo.getId(), paciente.getDocumento(), paciente.getEmail(), id);
        pacienteDb.setNombres(paciente.getNombres());
        pacienteDb.setApellidos(paciente.getApellidos());
        pacienteDb.setTipoDocumento(tipo);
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
        if (paciente.getTipoDocumento() != null) {
            pacienteDb.setTipoDocumento(buscarTipoDocumento(paciente.getTipoDocumento()));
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
        validarDuplicados(pacienteDb.getTipoDocumento().getId(),
                pacienteDb.getDocumento(), pacienteDb.getEmail(), id);
        return pacienteRepository.save(pacienteDb);
    }

    // Un paciente activo en una lista de espera no se puede eliminar. Si ya se retiro
    // (o su cita fue asignada), se elimina junto con su historial de la lista.
    @Override
    @Transactional
    public void deleteById(Integer id) {
        findById(id);
        if (listaEsperaService.estaActivoEnListaDeEspera(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No es posible eliminar al paciente porque está activo en una lista de espera");
        }
        listaEsperaService.eliminarHistorialDelPaciente(id);
        pacienteRepository.deleteById(id);
    }

    // Busca el tipo completo en el catalogo a partir del id recibido.
    private TipoDocumento buscarTipoDocumento(TipoDocumento tipo) {
        if (tipo == null || tipo.getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El tipo de documento es obligatorio");
        }
        return tipoDocumentoRepository.findById(tipo.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "El tipo de documento no es válido"));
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
    private void validarDuplicados(Integer tipoDocumentoId, String documento,
                                   String email, Integer idActual) {
        boolean documentoExiste = idActual == null
                ? pacienteRepository.existsByTipoDocumento_IdAndDocumento(tipoDocumentoId, documento)
                : pacienteRepository.existsByTipoDocumento_IdAndDocumentoAndIdNot(
                tipoDocumentoId, documento, idActual);
        if (documentoExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ya existe un paciente con ese tipo y número de documento");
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
