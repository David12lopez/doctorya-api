package com.doctorya.services.impl;

import com.doctorya.dtos.PacienteParcialRequest;
import com.doctorya.dtos.PacienteRequest;
import com.doctorya.dtos.PacienteResponse;
import com.doctorya.dtos.TipoDocumentoReferencia;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.mappers.PacienteMapper;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import com.doctorya.services.IPacienteService;
import com.doctorya.services.IListaEsperaService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.doctorya.exception.ConflictoException;
import com.doctorya.exception.RecursoNoEncontradoException;
import com.doctorya.exception.SolicitudInvalidaException;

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
    private final PacienteMapper mapper;
    private final Clock reloj;

    @Override
    public List<PacienteResponse> findAll() {
        return pacienteRepository.findByActivoTrue().stream().map(mapper::aRespuesta).toList();
    }

    @Override
    public PacienteResponse findById(Integer id) {
        return mapper.aRespuesta(buscarActivo(id));
    }

    @Override
    public PacienteResponse save(PacienteRequest request) {
        TipoDocumento tipo = buscarTipoDocumento(request.getTipoDocumento());
        validarDuplicados(tipo.getId(), request.getDocumento(), request.getEmail(), null);
        return mapper.aRespuesta(pacienteRepository.save(mapper.nuevo(request, tipo)));
    }

    @Override
    public PacienteResponse update(Integer id, PacienteRequest request) {
        Paciente pacienteDb = buscarActivo(id);
        TipoDocumento tipo = buscarTipoDocumento(request.getTipoDocumento());
        validarDuplicados(tipo.getId(), request.getDocumento(), request.getEmail(), id);
        mapper.copiar(request, tipo, pacienteDb);
        return mapper.aRespuesta(pacienteRepository.save(pacienteDb));
    }

    @Override
    public PacienteResponse patch(Integer id, PacienteParcialRequest cambios) {
        Paciente pacienteDb = buscarActivo(id);
        TipoDocumento tipo = cambios.getTipoDocumento() == null ? null : buscarTipoDocumento(cambios.getTipoDocumento());
        mapper.aplicar(cambios, tipo, pacienteDb);
        validarPaciente(pacienteDb);
        validarDuplicados(pacienteDb.getTipoDocumento().getId(),
                pacienteDb.getDocumento(), pacienteDb.getEmail(), id);
        return mapper.aRespuesta(pacienteRepository.save(pacienteDb));
    }

    // Baja logica: el paciente queda inactivo y conserva su historico. Si sigue activo en una
    // lista de espera no se puede dar de baja.
    @Override
    @Transactional
    public void deleteById(Integer id) {
        Paciente paciente = buscarActivo(id);
        if (listaEsperaService.estaActivoEnListaDeEspera(id)) {
            throw new ConflictoException("No es posible eliminar al paciente porque está activo en una lista de espera");
        }
        paciente.setActivo(false);
        paciente.setFechaBaja(LocalDateTime.now(reloj));
        pacienteRepository.save(paciente);
    }

    @Override
    @Transactional
    public PacienteResponse reactivar(Integer id) {
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente no encontrado"));
        if (paciente.isActivo()) {
            throw new ConflictoException("El paciente ya está activo");
        }
        paciente.setActivo(true);
        paciente.setFechaBaja(null);
        return mapper.aRespuesta(pacienteRepository.save(paciente));
    }

    private Paciente buscarActivo(Integer id) {
        return pacienteRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Paciente no encontrado"));
    }

    // Busca el tipo completo en el catalogo a partir del id recibido.
    private TipoDocumento buscarTipoDocumento(TipoDocumentoReferencia tipo) {
        if (tipo == null || tipo.getId() == null) {
            throw new SolicitudInvalidaException("El tipo de documento es obligatorio");
        }
        return tipoDocumentoRepository.findById(tipo.getId())
                .orElseThrow(() -> new SolicitudInvalidaException("El tipo de documento no es válido"));
    }

    // Valida el paciente completo, ya con los cambios del PATCH aplicados.
    private void validarPaciente(Paciente paciente) {
        Set<ConstraintViolation<Paciente>> violaciones = validator.validate(paciente);
        if (!violaciones.isEmpty()) {
            String mensaje = violaciones.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining("; "));
            throw new SolicitudInvalidaException(mensaje);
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

    private ConflictoException conflicto(Paciente existente, String dato) {
        if (existente.isActivo()) {
            return new ConflictoException("Ya existe un paciente con ese " + dato);
        }
        return new ConflictoException("Ya existe un paciente dado de baja con ese " + dato
                        + ". Reactívelo con POST /api/pacientes/" + existente.getId() + "/reactivacion");
    }
}
