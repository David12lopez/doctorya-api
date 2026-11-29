package com.doctorya.controller;

import com.doctorya.dto.CrearMedicoRequest;
import com.doctorya.dto.CrearMedicoResponse;
import com.doctorya.dto.MedicoResponse;
import com.doctorya.service.MedicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Recibe las solicitudes HTTP relacionadas con los medicos.
@RestController
@RequestMapping("/api/medicos")
@RequiredArgsConstructor
public class MedicoController {

    private final MedicoService medicoService;

    // Valida los datos, registra el medico y responde con HTTP 201.
    @PostMapping
    public ResponseEntity<CrearMedicoResponse> crear(
            @Valid @RequestBody CrearMedicoRequest request
    ) {
        CrearMedicoResponse response = medicoService.crear(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Consulta un medico por su identificador y responde con HTTP 200.
    @GetMapping("/{id}")
    public ResponseEntity<MedicoResponse> consultarPorId(
            @PathVariable("id") Long id
    ) {
        // Los identificadores generados por la base son positivos.
        if (id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Datos inválidos"
            );
        }

        MedicoResponse response = medicoService.consultarPorId(id);

        return ResponseEntity.ok(response);
    }
}