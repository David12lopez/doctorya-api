package com.doctorya.controllers;

import com.doctorya.dtos.GuardarHorarioResponse;
import com.doctorya.dtos.HorarioAtencionRequest;
import com.doctorya.dtos.HorarioAtencionResponse;
import com.doctorya.dtos.MensajeResponse;
import com.doctorya.services.IHorarioAtencionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Horarios de atencion de cada medico (HU11).
@RestController
@RequestMapping("/medicos/{medicoId}/horarios")
@RequiredArgsConstructor
public class HorarioAtencionController {

    private final IHorarioAtencionService horarioAtencionService;

    @PostMapping
    public ResponseEntity<GuardarHorarioResponse> crear(
            @PathVariable("medicoId") Long medicoId,
            @Valid @RequestBody HorarioAtencionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(horarioAtencionService.crear(medicoId, request));
    }

    @GetMapping
    public ResponseEntity<List<HorarioAtencionResponse>> listar(@PathVariable("medicoId") Long medicoId) {
        return ResponseEntity.ok(horarioAtencionService.listar(medicoId));
    }

    @PutMapping("/{horarioId}")
    public ResponseEntity<GuardarHorarioResponse> actualizar(
            @PathVariable("medicoId") Long medicoId,
            @PathVariable("horarioId") Long horarioId,
            @Valid @RequestBody HorarioAtencionRequest request) {
        return ResponseEntity.ok(horarioAtencionService.actualizar(medicoId, horarioId, request));
    }

    @DeleteMapping("/{horarioId}")
    public ResponseEntity<MensajeResponse> eliminar(
            @PathVariable("medicoId") Long medicoId, @PathVariable("horarioId") Long horarioId) {
        horarioAtencionService.eliminar(medicoId, horarioId);
        return ResponseEntity.ok(new MensajeResponse("Horario de atención eliminado correctamente"));
    }
}
