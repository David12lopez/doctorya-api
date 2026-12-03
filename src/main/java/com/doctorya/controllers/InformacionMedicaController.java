package com.doctorya.controllers;

import com.doctorya.dtos.ActualizarRegistroMedicoRequest;
import com.doctorya.dtos.GuardarRegistroMedicoResponse;
import com.doctorya.dtos.RegistroMedicoRequest;
import com.doctorya.dtos.RegistroMedicoResponse;
import com.doctorya.services.IInformacionMedicaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Informacion medica de los pacientes (HU09). Va aparte de /pacientes para proteger la confidencialidad:
// cada llamada exige el encabezado X-Medico-Id con un medico que tenga el permiso (provisional hasta el login).
@RestController
@RequestMapping("/pacientes/{pacienteId}/informacion-medica")
@RequiredArgsConstructor
public class InformacionMedicaController {

    private static final String ENCABEZADO_MEDICO = "X-Medico-Id";

    private final IInformacionMedicaService informacionMedicaService;

    @PostMapping
    public ResponseEntity<GuardarRegistroMedicoResponse> registrar(
            @PathVariable("pacienteId") Integer pacienteId,
            @RequestHeader(value = ENCABEZADO_MEDICO, required = false) Long medicoId,
            @Valid @RequestBody RegistroMedicoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(informacionMedicaService.registrar(pacienteId, request, medicoId));
    }

    @GetMapping
    public ResponseEntity<List<RegistroMedicoResponse>> consultar(
            @PathVariable("pacienteId") Integer pacienteId,
            @RequestHeader(value = ENCABEZADO_MEDICO, required = false) Long medicoId) {
        return ResponseEntity.ok(informacionMedicaService.consultar(pacienteId, medicoId));
    }

    @PutMapping("/{registroId}")
    public ResponseEntity<GuardarRegistroMedicoResponse> actualizar(
            @PathVariable("pacienteId") Integer pacienteId,
            @PathVariable("registroId") Long registroId,
            @RequestHeader(value = ENCABEZADO_MEDICO, required = false) Long medicoId,
            @Valid @RequestBody ActualizarRegistroMedicoRequest request) {
        return ResponseEntity.ok(informacionMedicaService.actualizar(pacienteId, registroId, request, medicoId));
    }

    @GetMapping("/{registroId}/historial")
    public ResponseEntity<List<RegistroMedicoResponse>> historial(
            @PathVariable("pacienteId") Integer pacienteId,
            @PathVariable("registroId") Long registroId,
            @RequestHeader(value = ENCABEZADO_MEDICO, required = false) Long medicoId) {
        return ResponseEntity.ok(informacionMedicaService.historial(pacienteId, registroId, medicoId));
    }
}
