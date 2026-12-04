package com.doctorya.controllers;

import com.doctorya.dtos.ProcesarRecordatoriosResponse;
import com.doctorya.dtos.RecordatorioCitaResponse;
import com.doctorya.services.IRecordatorioCitaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Endpoints de la HU04 - Recibir recordatorios de citas medicas.
@RestController
@RequiredArgsConstructor
public class RecordatorioCitaController {

    private final IRecordatorioCitaService recordatorioService;

    // Lanza a mano la misma revision que hace la tarea programada.
    @PostMapping("/recordatorios/procesar")
    public ResponseEntity<ProcesarRecordatoriosResponse> procesar() {
        return ResponseEntity.ok(recordatorioService.procesarPendientes());
    }

    @GetMapping("/citas/{citaId}/recordatorios")
    public ResponseEntity<List<RecordatorioCitaResponse>> consultar(@PathVariable Long citaId) {
        return ResponseEntity.ok(recordatorioService.consultarPorCita(citaId));
    }
}
