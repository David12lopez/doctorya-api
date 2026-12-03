package com.doctorya.controllers;
import com.doctorya.dtos.*;
import com.doctorya.services.ICitaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/citas") @RequiredArgsConstructor
public class CitaController {
    private final ICitaService citas;
    @PostMapping
    public ResponseEntity<CrearCitaResponse> crear(@Valid @RequestBody CrearCitaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(citas.crearCita(request));
    }
    @GetMapping("/{citaId}")
    public CitaResponse consultar(@PathVariable("citaId") Long citaId) {
        return citas.consultar(citaId);
    }
}
