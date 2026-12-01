package com.doctorya.controller;

import com.doctorya.dto.ActualizarMedicoRequest;
import com.doctorya.dto.CrearMedicoRequest;
import com.doctorya.dto.CrearMedicoResponse;
import com.doctorya.dto.MedicoResponse;
import com.doctorya.service.MedicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/medicos")
@RequiredArgsConstructor
public class MedicoController {

    private final MedicoService medicoService;

    @PostMapping
    public ResponseEntity<CrearMedicoResponse> crear(@Valid @RequestBody CrearMedicoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medicoService.crear(request));
    }

    @GetMapping
    public ResponseEntity<List<MedicoResponse>> listar() {
        return ResponseEntity.ok(medicoService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MedicoResponse> consultarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(medicoService.consultarPorId(id));
    }

    // PUT recibe los mismos campos obligatorios que la creacion.
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, String>> actualizar(
            @PathVariable("id") Long id, @Valid @RequestBody CrearMedicoRequest request) {
        medicoService.actualizar(id, request);
        return ResponseEntity.ok(Map.of("mensaje", "Datos actualizados"));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Map<String, String>> actualizarParcial(
            @PathVariable("id") Long id, @RequestBody ActualizarMedicoRequest request) {
        medicoService.actualizarParcial(id, request);
        return ResponseEntity.ok(Map.of("mensaje", "Datos actualizados"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> eliminar(@PathVariable("id") Long id) {
        medicoService.eliminar(id);
        return ResponseEntity.ok(Map.of("mensaje", "Médico eliminado"));
    }
}
