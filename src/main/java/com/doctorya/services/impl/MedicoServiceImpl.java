package com.doctorya.services.impl;

import com.doctorya.services.IMedicoService;
import com.doctorya.dtos.ActualizarMedicoRequest;
import com.doctorya.dtos.CrearMedicoRequest;
import com.doctorya.dtos.CrearMedicoResponse;
import com.doctorya.dtos.MedicoResponse;
import com.doctorya.entities.Medico;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPaisTelefonoRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import com.doctorya.repositories.ICitaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MedicoServiceImpl implements IMedicoService {

    private final IMedicoRepository medicoRepository;
    private final ITipoDocumentoRepository tipoDocumentoRepository;
    private final IPaisTelefonoRepository paisTelefonoRepository;
    private final Validator validator;
    private final ICitaRepository citaRepository;

    @Transactional
    @Override
    public CrearMedicoResponse crear(CrearMedicoRequest request) {
        Medico medico = new Medico();
        asignarDatos(medico, request);
        Medico guardado = medicoRepository.saveAndFlush(medico);
        return new CrearMedicoResponse("Médico creado", guardado.getId(),
                guardado.getNombres() + " " + guardado.getApellidos());
    }

    @Transactional(readOnly = true)
    @Override
    public List<MedicoResponse> listar() {
        return medicoRepository.findByActivoTrueOrderByIdAsc().stream()
                .map(this::convertirRespuesta).toList();
    }

    @Transactional(readOnly = true)
    @Override
    public MedicoResponse consultarPorId(Long id) {
        return convertirRespuesta(buscarMedico(id));
    }

    // PUT reemplaza los datos editables. La formacion puede quedar sin informacion.
    @Transactional
    @Override
    public MedicoResponse actualizar(Long id, CrearMedicoRequest request) {
        Medico medico = bloquearMedicoActivo(id);
        asignarDatos(medico, request);
        return convertirRespuesta(medicoRepository.saveAndFlush(medico));
    }

    @Transactional
    @Override
    public MedicoResponse actualizarParcial(Long id, ActualizarMedicoRequest cambios) {
        Medico medico = bloquearMedicoActivo(id);
        CrearMedicoRequest datos = new CrearMedicoRequest();

        // Partimos de los datos guardados y cambiamos solo los campos recibidos.
        datos.setNombres(cambios.contiene("nombres") ? cambios.getNombres() : medico.getNombres());
        datos.setApellidos(cambios.contiene("apellidos") ? cambios.getApellidos() : medico.getApellidos());
        datos.setTipoDocumentoId(cambios.contiene("tipoDocumentoId") ? cambios.getTipoDocumentoId() : medico.getTipoDocumento().getId());
        datos.setNumeroDocumento(cambios.contiene("numeroDocumento") ? cambios.getNumeroDocumento() : medico.getNumeroDocumento());
        datos.setCorreo(cambios.contiene("correo") ? cambios.getCorreo() : medico.getCorreo());
        datos.setPaisTelefonoId(cambios.contiene("paisTelefonoId") ? cambios.getPaisTelefonoId() : medico.getPaisTelefono().getId());
        datos.setTelefono(cambios.contiene("telefono") ? cambios.getTelefono() : medico.getTelefono());
        datos.setRegistroMedico(cambios.contiene("registroMedico") ? cambios.getRegistroMedico() : medico.getRegistroMedico());
        datos.setFormacion(cambios.contiene("formacion") ? cambios.getFormacion() : medico.getFormacion());

        // Se valida el resultado completo antes de modificar la entidad.
        asignarDatos(medico, datos);
        return convertirRespuesta(medicoRepository.saveAndFlush(medico));
    }

    @Transactional
    @Override
    public void eliminar(Long id) {
        Medico medico = bloquearMedicoActivo(id);
        if (citaRepository.existsByMedico_IdAndEstado_Nombre(id, "AGENDADA")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No es posible eliminar el médico porque tiene una cita agendada.");
        }
        medico.setActivo(false);
        medicoRepository.saveAndFlush(medico);
    }

    @Transactional
    @Override
    public void reactivar(Long id) {
        Medico medico = bloquearMedico(id);
        if (medico.isActivo()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El médico ya está activo");
        }
        medico.setActivo(true);
        medicoRepository.saveAndFlush(medico);
    }

    private Medico bloquearMedicoActivo(Long id) {
        Medico medico = bloquearMedico(id);
        if (!medico.isActivo()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado");
        }
        return medico;
    }

    private Medico bloquearMedico(Long id) {
        if (id == null || id <= 0) {
            throw datosInvalidos();
        }
        return medicoRepository.bloquearPorId(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
    }
    private Medico buscarMedico(Long id) {
        if (id == null || id <= 0) {
            throw datosInvalidos();
        }
        return medicoRepository.findByIdAndActivoTrue(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
    }

    private void asignarDatos(Medico medico, CrearMedicoRequest request) {
        if (!validator.validate(request).isEmpty()) {
            throw datosInvalidos();
        }
        var tipoDocumento = tipoDocumentoRepository.findById(request.getTipoDocumentoId())
                .orElseThrow(this::datosInvalidos);
        var paisTelefono = paisTelefonoRepository.findById(request.getPaisTelefonoId())
                .orElseThrow(this::datosInvalidos);

        // Los duplicados se buscan también entre médicos inactivos.
        Long id = medico.getId();
        boolean documentoExiste = id == null
                ? medicoRepository.existsByTipoDocumento_IdAndNumeroDocumento(
                        request.getTipoDocumentoId(), request.getNumeroDocumento())
                : medicoRepository.existsByTipoDocumento_IdAndNumeroDocumentoAndIdNot(
                        request.getTipoDocumentoId(), request.getNumeroDocumento(), id);
        if (documentoExiste) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Médico ya existente");
        }
        Long idExcluido = id == null ? 0L : id;
        medicoRepository.findFirstByRegistroMedicoAndIdNotOrderByIdAsc(request.getRegistroMedico(), idExcluido)
                .ifPresent(existente -> { throw duplicado("Registro", existente); });
        medicoRepository.findFirstByCorreoIgnoreCaseAndIdNotOrderByIdAsc(request.getCorreo(), idExcluido)
                .ifPresent(existente -> { throw duplicado("Correo", existente); });
        medico.setTipoDocumento(tipoDocumento);
        medico.setPaisTelefono(paisTelefono);
        medico.setNombres(request.getNombres());
        medico.setApellidos(request.getApellidos());
        medico.setNumeroDocumento(request.getNumeroDocumento());
        medico.setCorreo(request.getCorreo());
        medico.setTelefono(request.getTelefono());
        medico.setRegistroMedico(request.getRegistroMedico());
        medico.setFormacion(request.getFormacion());
    }

    private ResponseStatusException duplicado(String campo, Medico existente) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                campo + " ya asociado al médico " + existente.getNombres() + " " + existente.getApellidos());
    }

    private ResponseStatusException datosInvalidos() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos inválidos");
    }

    // La respuesta muestra los nombres de los catalogos en lugar de sus IDs.
    private MedicoResponse convertirRespuesta(Medico medico) {
        MedicoResponse response = new MedicoResponse();
        response.setId(medico.getId());
        response.setTipoDocumento(medico.getTipoDocumento().getNombre());
        response.setPaisTelefono(medico.getPaisTelefono().getNombre());
        response.setIndicativoPais(medico.getPaisTelefono().getIndicativoPais());
        response.setNombres(medico.getNombres());
        response.setApellidos(medico.getApellidos());
        response.setNumeroDocumento(medico.getNumeroDocumento());
        response.setCorreo(medico.getCorreo());
        response.setTelefono(medico.getTelefono());
        response.setRegistroMedico(medico.getRegistroMedico());
        response.setFormacion(medico.getFormacion());
        return response;
    }
}
