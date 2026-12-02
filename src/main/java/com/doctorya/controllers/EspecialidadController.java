package com.doctorya.controllers;

import com.doctorya.dtos.EspecialidadResponse;
import com.doctorya.dtos.MedicoResponse;
import com.doctorya.services.IListaEsperaService;
import com.doctorya.services.IMedicoEspecialidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Catalogo de especialidades para que el paciente elija (HU06, criterio 2).
@RestController
@RequestMapping("/especialidades")
@RequiredArgsConstructor
public class EspecialidadController {

    private final IListaEsperaService listaEsperaService;
    private final IMedicoEspecialidadService medicoEspecialidadService;

    @GetMapping
    public ResponseEntity<List<EspecialidadResponse>> listar() {
        return ResponseEntity.ok(listaEsperaService.listarEspecialidades());
    }

    // Medicos que tienen la especialidad (HU01 y HU02, criterio 3).
    @GetMapping("/{id}/medicos")
    public ResponseEntity<List<MedicoResponse>> medicosDeLaEspecialidad(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(medicoEspecialidadService.medicosPorEspecialidad(id));
    }
}
