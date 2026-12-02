package com.doctorya.controllers;

import com.doctorya.entities.Paciente;
import com.doctorya.services.IPacienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pacientes")
@RequiredArgsConstructor
public class PacienteController {

    private final IPacienteService pacienteService;

    @GetMapping
    public List<Paciente> findAll() {
        return pacienteService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Paciente> findById(@PathVariable Integer id) {
        return ResponseEntity.ok(pacienteService.findById(id));
    }

    @PostMapping
    public ResponseEntity<Paciente> save(@Valid @RequestBody Paciente paciente) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pacienteService.save(paciente));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Paciente> update(@PathVariable Integer id, @Valid @RequestBody Paciente paciente) {
        return ResponseEntity.ok(pacienteService.update(id, paciente));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Paciente> patch(@PathVariable Integer id, @RequestBody Paciente paciente) {
        return ResponseEntity.ok(pacienteService.patch(id, paciente));
    }

    @PostMapping("/{id}/reactivacion")
    public ResponseEntity<Paciente> reactivar(@PathVariable Integer id) {
        return ResponseEntity.ok(pacienteService.reactivar(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable Integer id) {
        pacienteService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
