package com.doctorya.controllers;

import com.doctorya.dtos.EspecialidadResponse;
import com.doctorya.dtos.EspecialidadesMedicoRequest;
import com.doctorya.dtos.EspecialidadesMedicoResponse;
import com.doctorya.services.IMedicoEspecialidadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Especialidades de cada medico (HU11).
@RestController
@RequestMapping("/medicos/{medicoId}/especialidades")
@RequiredArgsConstructor
public class MedicoEspecialidadController {

    private final IMedicoEspecialidadService medicoEspecialidadService;

    @GetMapping
    public ResponseEntity<List<EspecialidadResponse>> consultar(@PathVariable("medicoId") Long medicoId) {
        return ResponseEntity.ok(medicoEspecialidadService.consultar(medicoId));
    }

    // Reemplaza las especialidades del medico por las enviadas.
    @PutMapping
    public ResponseEntity<EspecialidadesMedicoResponse> asignar(
            @PathVariable("medicoId") Long medicoId,
            @Valid @RequestBody EspecialidadesMedicoRequest request) {
        return ResponseEntity.ok(medicoEspecialidadService.asignar(medicoId, request));
    }
}
