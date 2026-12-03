package com.doctorya.services.impl;

import com.doctorya.dtos.EspecialidadResponse;
import com.doctorya.dtos.EspecialidadesMedicoRequest;
import com.doctorya.dtos.EspecialidadesMedicoResponse;
import com.doctorya.dtos.MedicoResponse;
import com.doctorya.entities.Especialidad;
import com.doctorya.entities.Medico;
import com.doctorya.entities.MedicoEspecialidad;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.services.IMedicoEspecialidadService;
import com.doctorya.services.IMedicoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MedicoEspecialidadServiceImpl implements IMedicoEspecialidadService {

    private final IMedicoRepository medicoRepository;
    private final IEspecialidadRepository especialidadRepository;
    private final IMedicoEspecialidadRepository medicoEspecialidadRepository;
    private final IMedicoService medicoService;

    @Transactional
    @Override
    public EspecialidadesMedicoResponse asignar(Long medicoId, EspecialidadesMedicoRequest request) {
        Medico medico = buscarMedico(medicoId);
        Set<Integer> pedidas = new HashSet<>(request.getEspecialidadIds());
        List<Especialidad> encontradas = especialidadRepository.findAllById(pedidas);
        if (encontradas.size() != pedidas.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alguna especialidad no es válida");
        }

        // Se aplica solo la diferencia: quita las que sobran y agrega las que faltan.
        List<MedicoEspecialidad> actuales = medicoEspecialidadRepository.findByMedico_IdOrderByEspecialidad_IdAsc(medicoId);
        Set<Integer> yaAsignadas = actuales.stream()
                .map(me -> me.getEspecialidad().getId()).collect(Collectors.toSet());
        medicoEspecialidadRepository.deleteAll(actuales.stream()
                .filter(me -> !pedidas.contains(me.getEspecialidad().getId())).toList());
        medicoEspecialidadRepository.flush();
        medicoEspecialidadRepository.saveAll(encontradas.stream()
                .filter(e -> !yaAsignadas.contains(e.getId()))
                .map(e -> new MedicoEspecialidad(medico, e)).toList());

        return new EspecialidadesMedicoResponse("Especialidades asignadas correctamente", consultar(medicoId));
    }

    @Transactional(readOnly = true)
    @Override
    public List<EspecialidadResponse> consultar(Long medicoId) {
        buscarMedico(medicoId);
        return medicoEspecialidadRepository.findByMedico_IdOrderByEspecialidad_IdAsc(medicoId).stream()
                .map(me -> new EspecialidadResponse(me.getEspecialidad().getId(), me.getEspecialidad().getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<MedicoResponse> medicosPorEspecialidad(Integer especialidadId) {
        especialidadRepository.findById(especialidadId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Especialidad no encontrada"));
        return medicoEspecialidadRepository.findByEspecialidad_IdOrderByMedico_IdAsc(especialidadId).stream()
                .filter(me -> me.getMedico().isActivo())
                .map(me -> medicoService.consultarPorId(me.getMedico().getId()))
                .toList();
    }

    private Medico buscarMedico(Long id) {
        return medicoRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
    }
}
