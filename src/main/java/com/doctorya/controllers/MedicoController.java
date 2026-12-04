package com.doctorya.controllers;

import com.doctorya.dtos.ActualizarMedicoRequest;
import com.doctorya.dtos.CrearMedicoRequest;
import com.doctorya.dtos.CrearMedicoResponse;
import com.doctorya.dtos.MedicoResponse;
import com.doctorya.dtos.MensajeResponse;
import com.doctorya.services.IMedicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/medicos")
@RequiredArgsConstructor
public class MedicoController {

    private final IMedicoService medicoService;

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
    public ResponseEntity<MensajeResponse> actualizar(
            @PathVariable("id") Long id, @Valid @RequestBody CrearMedicoRequest request) {
        medicoService.actualizar(id, request);
        return ResponseEntity.ok(new MensajeResponse("Datos actualizados"));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<MensajeResponse> actualizarParcial(
            @PathVariable("id") Long id, @RequestBody ActualizarMedicoRequest request) {
        medicoService.actualizarParcial(id, request);
        return ResponseEntity.ok(new MensajeResponse("Datos actualizados"));
    }

    @PostMapping("/{id}/reactivacion")
    public ResponseEntity<MensajeResponse> reactivar(@PathVariable("id") Long id) {
        medicoService.reactivar(id);
        return ResponseEntity.ok(new MensajeResponse("Médico reactivado"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<MensajeResponse> eliminar(@PathVariable("id") Long id) {
        medicoService.eliminar(id);
        return ResponseEntity.ok(new MensajeResponse("Médico eliminado"));
    }
}
