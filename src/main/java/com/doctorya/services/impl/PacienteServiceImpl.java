package com.doctorya.services.impl;

import com.doctorya.entities.Paciente;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import com.doctorya.services.IPacienteService;
import com.doctorya.services.IListaEsperaService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements IPacienteService {

    private final IPacienteRepository pacienteRepository;
    private final ITipoDocumentoRepository tipoDocumentoRepository;
    private final IListaEsperaService listaEsperaService;
    private final Validator validator;
    private final Clock reloj;

    @Override
    public List<Paciente> findAll() {
        return pacienteRepository.findByActivoTrue();
    }

    @Override
    public Paciente findById(Integer id) {
        return pacienteRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Paciente no encontrado"));
    }

    @Override
    public Paciente save(Paciente paciente) {
        paciente.setId(null);
        paciente.setActivo(true);
        paciente.setFechaBaja(null);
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

    // Baja logica: el paciente queda inactivo y conserva su historico. Si sigue activo en una
    // lista de espera no se puede dar de baja.
    @Override
    @Transactional
    public void deleteById(Integer id) {
        Paciente paciente = findById(id);
        if (listaEsperaService.estaActivoEnListaDeEspera(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No es posible eliminar al paciente porque está activo en una lista de espera");
        }
        paciente.setActivo(false);
        paciente.setFechaBaja(LocalDateTime.now(reloj));
        pacienteRepository.save(paciente);
    }

    @Override
    @Transactional
    public Paciente reactivar(Integer id) {
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Paciente no encontrado"));
        if (paciente.isActivo()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El paciente ya está activo");
        }
        paciente.setActivo(true);
        paciente.setFechaBaja(null);
        return pacienteRepository.save(paciente);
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

    // idActual es null al crear; al editar excluye al propio paciente. Los pacientes dados de
    // baja cuentan: su documento y correo siguen ocupados hasta reactivarlos.
    private void validarDuplicados(Integer tipoDocumentoId, String documento,
                                   String email, Integer idActual) {
        pacienteRepository.findByTipoDocumento_IdAndDocumento(tipoDocumentoId, documento)
                .filter(existente -> !existente.getId().equals(idActual))
                .ifPresent(existente -> {
                    throw conflicto(existente, "tipo y número de documento");
                });
        pacienteRepository.findByEmail(email)
                .filter(existente -> !existente.getId().equals(idActual))
                .ifPresent(existente -> {
                    throw conflicto(existente, "email");
                });
    }

    private ResponseStatusException conflicto(Paciente existente, String dato) {
        if (existente.isActivo()) {
            return new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ya existe un paciente con ese " + dato);
        }
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "Ya existe un paciente dado de baja con ese " + dato
                        + ". Reactívelo con POST /api/pacientes/" + existente.getId() + "/reactivacion");
    }
}
