package com.doctorya.controllers;

import com.doctorya.dtos.DisponibilidadResponse;
import com.doctorya.services.IDisponibilidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// Espacios libres para agendar citas (HU11; los usan HU01 y HU02).
@RestController
@RequestMapping("/disponibilidad")
@RequiredArgsConstructor
public class DisponibilidadController {

    private final IDisponibilidadService disponibilidadService;

    // Ejemplo: /api/disponibilidad?especialidadId=1&desde=2026-12-14&hasta=2026-12-20
    @GetMapping
    public ResponseEntity<DisponibilidadResponse> consultar(
            @RequestParam(name = "especialidadId", required = false) Integer especialidadId,
            @RequestParam(name = "medicoId", required = false) Long medicoId,
            @RequestParam(name = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(name = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(disponibilidadService.consultar(especialidadId, medicoId, desde, hasta));
    }
}
