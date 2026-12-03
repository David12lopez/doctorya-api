package com.doctorya.controllers.asistencia;

import com.doctorya.dtos.asistencia.AsistenciaRegistradaResponse;
import com.doctorya.dtos.asistencia.CitaDelDiaResponse;
import com.doctorya.dtos.asistencia.HistorialAsistenciaResponse;
import com.doctorya.dtos.asistencia.RegistrarAsistenciaRequest;
import com.doctorya.services.asistencia.IAsistenciaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// HU05 - Registrar asistencia de pacientes a citas medicas.
@RestController
@RequiredArgsConstructor
public class AsistenciaController {

    private final IAsistenciaService asistenciaService;

    @GetMapping("/medicos/{medicoId}/citas-del-dia")
    public List<CitaDelDiaResponse> citasDelDia(
            @PathVariable("medicoId") Long medicoId,
            @RequestParam(value = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return asistenciaService.citasDelDia(medicoId, fecha);
    }

    // Provisional: mientras no haya login, el medico llega en el encabezado X-Medico-Id.
    @PostMapping("/citas/{citaId}/asistencia")
    public ResponseEntity<AsistenciaRegistradaResponse> registrar(
            @PathVariable("citaId") Long citaId,
            @RequestHeader(value = "X-Medico-Id", required = false) Long medicoId,
            @Valid @RequestBody RegistrarAsistenciaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(asistenciaService.registrar(citaId, medicoId, request));
    }

    // Provisional: el profesional que consulta llega en el encabezado X-Medico-Id (ver criterio 8).
    @GetMapping("/medicos/{medicoId}/asistencias")
    public List<HistorialAsistenciaResponse> historial(
            @PathVariable("medicoId") Long medicoId,
            @RequestHeader(value = "X-Medico-Id", required = false) Long solicitanteId,
            @RequestParam(value = "desde", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(value = "hasta", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(value = "resultado", required = false) String resultado) {
        return asistenciaService.historial(medicoId, solicitanteId, desde, hasta, resultado);
    }
}
