package com.doctorya.controllers;

import com.doctorya.dtos.CitaCanceladaResponse;
import com.doctorya.services.ICancelacionCitaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Cancelacion basica de citas (necesaria para la HU04).
@RestController
@RequiredArgsConstructor
public class CancelacionCitaController {

    private final ICancelacionCitaService cancelacionService;

    @PatchMapping("/citas/{citaId}/cancelacion")
    public ResponseEntity<CitaCanceladaResponse> cancelar(@PathVariable Long citaId) {
        return ResponseEntity.ok(cancelacionService.cancelar(citaId));
    }
}
