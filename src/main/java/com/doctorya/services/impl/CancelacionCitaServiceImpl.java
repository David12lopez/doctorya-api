package com.doctorya.services.impl;

import com.doctorya.dtos.CitaCanceladaResponse;
import com.doctorya.entities.Cita;
import com.doctorya.entities.EstadoCita;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IEstadoCitaRepository;
import com.doctorya.services.ICancelacionCitaService;
import lombok.RequiredArgsConstructor;
import com.doctorya.services.CitaCancelada;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;

// Cancelacion basica de una cita (la usa la HU04 para no enviar recordatorios a citas canceladas).
@Service
@RequiredArgsConstructor
public class CancelacionCitaServiceImpl implements ICancelacionCitaService {

    static final int ESTADO_CANCELADA = 2;
    static final String CANCELADA = "CANCELADA";

    private final ICitaRepository citaRepository;
    private final IEstadoCitaRepository estadoRepository;
    private final Clock reloj;
    private final ApplicationEventPublisher eventos;

    @Override
    @Transactional
    public CitaCanceladaResponse cancelar(Long citaId) {
        Cita cita = citaRepository.findById(citaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
        if (CANCELADA.equals(cita.getEstado().getNombre())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cita ya está cancelada");
        }
        if (!cita.getFechaHoraInicio().isAfter(LocalDateTime.now(reloj))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No es posible cancelar una cita que ya pasó");
        }
        EstadoCita cancelada = estadoRepository.findById(ESTADO_CANCELADA)
                .orElseThrow(() -> new IllegalStateException("Falta el estado CANCELADA en el catálogo de citas"));
        cita.setEstado(cancelada);
        // Libera el espacio del medico: la restriccion uk_cita_slot solo cuenta los valores 1.
        cita.setSlotOcupado(null);
        citaRepository.save(cita);
        // La lista de espera ofrece el horario liberado despues del commit (LiberacionHorarioPorCancelacion).
        eventos.publishEvent(new CitaCancelada(cita.getCitaId(), cita.getMedico().getId(),
                cita.getEspecialidad().getId(), cita.getFechaHoraInicio()));
        return new CitaCanceladaResponse("Cita cancelada", cita.getCitaId(), CANCELADA);
    }
}
