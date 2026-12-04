package com.doctorya.controllers;

import com.doctorya.dtos.ActualizarPerfilRequest;
import com.doctorya.dtos.PerfilActualizadoResponse;
import com.doctorya.dtos.PerfilPacienteResponse;
import com.doctorya.services.IPerfilPacienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Endpoints de la HU08 - Editar informacion del perfil del paciente.
@RestController
@RequestMapping("/pacientes/{id}/perfil")
@RequiredArgsConstructor
public class PerfilPacienteController {

    // Provisional hasta que exista autenticacion: identifica al paciente que hace la solicitud.
    static final String ENCABEZADO_PACIENTE = "X-Paciente-Id";

    private final IPerfilPacienteService perfilService;

    @GetMapping
    public ResponseEntity<PerfilPacienteResponse> consultar(
            @PathVariable Integer id,
            @RequestHeader(value = ENCABEZADO_PACIENTE, required = false) Integer usuarioId) {
        return ResponseEntity.ok(perfilService.consultar(id, usuarioId));
    }

    @PutMapping
    public ResponseEntity<PerfilActualizadoResponse> actualizar(
            @PathVariable Integer id,
            @RequestHeader(value = ENCABEZADO_PACIENTE, required = false) Integer usuarioId,
            @Valid @RequestBody ActualizarPerfilRequest request) {
        return ResponseEntity.ok(perfilService.actualizar(id, usuarioId, request));
    }
}
