package com.doctorya.controller;

import com.doctorya.dto.EspecialidadResponse;
import com.doctorya.service.ListaEsperaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Catalogo de especialidades para que el paciente elija (HU06, criterio 2).
@RestController
@RequestMapping("/api/especialidades")
@RequiredArgsConstructor
public class EspecialidadController {

    private final ListaEsperaService listaEsperaService;

    @GetMapping
    public ResponseEntity<List<EspecialidadResponse>> listar() {
        return ResponseEntity.ok(listaEsperaService.listarEspecialidades());
    }
}
