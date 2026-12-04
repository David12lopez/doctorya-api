package com.doctorya.controllers;

import com.doctorya.dtos.PacienteParcialRequest;
import com.doctorya.dtos.PacienteRequest;
import com.doctorya.dtos.PacienteResponse;
import com.doctorya.services.IPacienteService;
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
@RequestMapping("/pacientes")
@RequiredArgsConstructor
public class PacienteController {

    private final IPacienteService pacienteService;

    @GetMapping
    public List<PacienteResponse> findAll() {
        return pacienteService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<PacienteResponse> findById(@PathVariable Integer id) {
        return ResponseEntity.ok(pacienteService.findById(id));
    }

    @PostMapping
    public ResponseEntity<PacienteResponse> save(@Valid @RequestBody PacienteRequest paciente) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pacienteService.save(paciente));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PacienteResponse> update(@PathVariable Integer id, @Valid @RequestBody PacienteRequest paciente) {
        return ResponseEntity.ok(pacienteService.update(id, paciente));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<PacienteResponse> patch(@PathVariable Integer id, @RequestBody PacienteParcialRequest cambios) {
        return ResponseEntity.ok(pacienteService.patch(id, cambios));
    }

    @PostMapping("/{id}/reactivacion")
    public ResponseEntity<PacienteResponse> reactivar(@PathVariable Integer id) {
        return ResponseEntity.ok(pacienteService.reactivar(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable Integer id) {
        pacienteService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
