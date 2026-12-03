package com.doctorya.services.impl;

import com.doctorya.dtos.ActualizarRegistroMedicoRequest;
import com.doctorya.dtos.GuardarRegistroMedicoResponse;
import com.doctorya.dtos.RegistroMedicoRequest;
import com.doctorya.dtos.RegistroMedicoResponse;
import com.doctorya.dtos.acceso.AccesoResponse;
import com.doctorya.entities.Medico;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.RegistroMedico;
import com.doctorya.mappers.RegistroMedicoMapper;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.repositories.IRegistroMedicoRepository;
import com.doctorya.services.IInformacionMedicaService;
import com.doctorya.services.acceso.IAccesoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InformacionMedicaServiceImpl implements IInformacionMedicaService {

    static final String PERMISO_VER = "INFO_MEDICA_VER";
    static final String PERMISO_ESCRIBIR = "INFO_MEDICA_ESCRIBIR";

    private final IRegistroMedicoRepository registroRepository;
    private final IPacienteRepository pacienteRepository;
    private final IMedicoRepository medicoRepository;
    private final IAccesoService accesoService;
    private final RegistroMedicoMapper mapper;
    private final Clock reloj;

    @Transactional
    @Override
    public GuardarRegistroMedicoResponse registrar(Integer pacienteId, RegistroMedicoRequest request, Long medicoId) {
        exigirPermiso(medicoId, PERMISO_ESCRIBIR);
        Paciente paciente = buscarPacienteActivo(pacienteId);

        RegistroMedico registro = new RegistroMedico();
        registro.setPaciente(paciente);
        registro.setTipo(request.getTipo());
        registro.setDescripcion(request.getDescripcion().trim());
        registro.setVersion(1);
        registro.setVigente(true);
        registro.setFechaRegistro(LocalDateTime.now(reloj));
        registro.setMedico(buscarMedico(medicoId));
        return new GuardarRegistroMedicoResponse("Información médica registrada correctamente",
                mapper.aRespuesta(registroRepository.saveAndFlush(registro)));
    }

    @Transactional(readOnly = true)
    @Override
    public List<RegistroMedicoResponse> consultar(Integer pacienteId, Long medicoId) {
        exigirPermiso(medicoId, PERMISO_VER);
        buscarPaciente(pacienteId);
        return registroRepository.findByPaciente_IdAndVigenteTrueOrderByTipoAscIdAsc(pacienteId).stream()
                .map(mapper::aRespuesta).toList();
    }

    @Transactional
    @Override
    public GuardarRegistroMedicoResponse actualizar(Integer pacienteId, Long registroId,
                                                    ActualizarRegistroMedicoRequest request, Long medicoId) {
        exigirPermiso(medicoId, PERMISO_ESCRIBIR);
        buscarPacienteActivo(pacienteId);
        RegistroMedico actual = registroRepository.buscarParaActualizar(registroId, pacienteId)
                .orElseThrow(this::registroNoEncontrado);
        if (!actual.isVigente()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El registro ya fue reemplazado por una versión más reciente");
        }

        RegistroMedico nueva = new RegistroMedico();
        nueva.setPaciente(actual.getPaciente());
        nueva.setTipo(actual.getTipo());
        nueva.setDescripcion(request.getDescripcion().trim());
        nueva.setVersion(actual.getVersion() + 1);
        nueva.setVigente(true);
        nueva.setRegistroOrigenId(origenDe(actual));
        nueva.setFechaRegistro(LocalDateTime.now(reloj));
        nueva.setMedico(buscarMedico(medicoId));

        actual.setVigente(false);
        registroRepository.save(actual);
        return new GuardarRegistroMedicoResponse("Información médica actualizada correctamente",
                mapper.aRespuesta(registroRepository.saveAndFlush(nueva)));
    }

    @Transactional(readOnly = true)
    @Override
    public List<RegistroMedicoResponse> historial(Integer pacienteId, Long registroId, Long medicoId) {
        exigirPermiso(medicoId, PERMISO_VER);
        buscarPaciente(pacienteId);
        RegistroMedico registro = registroRepository.findByIdAndPaciente_Id(registroId, pacienteId)
                .orElseThrow(this::registroNoEncontrado);
        Long origen = origenDe(registro);
        return registroRepository.findByIdOrRegistroOrigenIdOrderByVersionAsc(origen, origen).stream()
                .map(mapper::aRespuesta).toList();
    }

    // Mientras no exista el login, el medico llega en el encabezado X-Medico-Id (igual que en HU12).
    // El acceso se valida con los permisos del medico: INFO_MEDICA_VER o INFO_MEDICA_ESCRIBIR.
    private void exigirPermiso(Long medicoId, String permiso) {
        if (medicoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere el identificador del médico");
        }
        AccesoResponse acceso = accesoService.consultarAcceso(medicoId);
        if (!acceso.permisos().contains(permiso)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tiene permiso para acceder a la información médica");
        }
    }

    private Long origenDe(RegistroMedico registro) {
        return registro.getRegistroOrigenId() == null ? registro.getId() : registro.getRegistroOrigenId();
    }

    private Paciente buscarPaciente(Integer id) {
        return pacienteRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado"));
    }

    private Paciente buscarPacienteActivo(Integer id) {
        return pacienteRepository.findByIdAndActivoTrue(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado"));
    }

    private Medico buscarMedico(Long id) {
        return medicoRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
    }

    private ResponseStatusException registroNoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro médico no encontrado");
    }
}
