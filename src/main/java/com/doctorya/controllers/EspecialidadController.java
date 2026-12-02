package com.doctorya.controllers;

import com.doctorya.dtos.EspecialidadResponse;
import com.doctorya.services.IListaEsperaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Catalogo de especialidades para que el paciente elija (HU06, criterio 2).
@RestController
@RequestMapping("/especialidades")
@RequiredArgsConstructor
public class EspecialidadController {

    private final IListaEsperaService listaEsperaService;

    @GetMapping
    public ResponseEntity<List<EspecialidadResponse>> listar() {
        return ResponseEntity.ok(listaEsperaService.listarEspecialidades());
    }
}
