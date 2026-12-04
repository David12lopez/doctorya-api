package com.doctorya.controllers;
import com.doctorya.dtos.CitaResponse;
import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.dtos.CrearCitaResponse;
import com.doctorya.services.ICitaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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
