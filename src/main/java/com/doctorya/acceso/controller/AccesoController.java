package com.doctorya.acceso.controller;

import com.doctorya.acceso.dto.AccesoResponse;
import com.doctorya.acceso.dto.AuditoriaResponse;
import com.doctorya.acceso.dto.CambiarAccesoRequest;
import com.doctorya.acceso.dto.CambiarRolRequest;
import com.doctorya.acceso.dto.PermisoResponse;
import com.doctorya.acceso.dto.RolResponse;
import com.doctorya.acceso.service.AccesoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// HU12: gestion de permisos y accesos del personal medico.
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AccesoController {

    // Provisional hasta que exista autenticacion: identifica al administrador que hace el cambio.
    private static final String ENCABEZADO_ADMINISTRADOR = "X-Administrador-Id";

    private final AccesoService accesoService;

    @GetMapping("/roles")
    public ResponseEntity<List<RolResponse>> listarRoles() {
        return ResponseEntity.ok(accesoService.listarRoles());
    }

    @GetMapping("/permisos")
    public ResponseEntity<List<PermisoResponse>> listarPermisos() {
        return ResponseEntity.ok(accesoService.listarPermisos());
    }

    @GetMapping("/medicos/{id}/acceso")
    public ResponseEntity<AccesoResponse> consultarAcceso(@PathVariable("id") Long id) {
        return ResponseEntity.ok(accesoService.consultarAcceso(id));
    }

    @PutMapping("/medicos/{id}/rol")
    public ResponseEntity<Map<String, String>> cambiarRol(
            @PathVariable("id") Long id,
            @RequestHeader(value = ENCABEZADO_ADMINISTRADOR, required = false) Long administradorId,
            @Valid @RequestBody CambiarRolRequest request) {
        String mensaje = accesoService.cambiarRol(id, request.rolId(), administradorId);
        return ResponseEntity.ok(Map.of("mensaje", mensaje));
    }

    @PatchMapping("/medicos/{id}/acceso")
    public ResponseEntity<Map<String, String>> cambiarAcceso(
            @PathVariable("id") Long id,
            @RequestHeader(value = ENCABEZADO_ADMINISTRADOR, required = false) Long administradorId,
            @Valid @RequestBody CambiarAccesoRequest request) {
        String mensaje = accesoService.cambiarAcceso(id, request.activo(), administradorId);
        return ResponseEntity.ok(Map.of("mensaje", mensaje));
    }

    @GetMapping("/auditoria/permisos")
    public ResponseEntity<List<AuditoriaResponse>> consultarAuditoria(
            @RequestParam(value = "medicoId", required = false) Long medicoId,
            @RequestParam(value = "desde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(value = "hasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(accesoService.consultarAuditoria(medicoId, desde, hasta));
    }
}
