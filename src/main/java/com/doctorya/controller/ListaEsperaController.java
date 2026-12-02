package com.doctorya.controller;

import com.doctorya.dto.AceptarOfertaResponse;
import com.doctorya.dto.HorarioLiberadoRequest;
import com.doctorya.dto.HorarioLiberadoResponse;
import com.doctorya.dto.InscribirListaEsperaRequest;
import com.doctorya.dto.InscribirListaEsperaResponse;
import com.doctorya.dto.MensajeResponse;
import com.doctorya.dto.OfertaResponse;
import com.doctorya.dto.RechazarOfertaResponse;
import com.doctorya.dto.SolicitudListaEsperaResponse;
import com.doctorya.service.ListaEsperaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Endpoints de la HU06 - Gestionar listas de espera de citas medicas.
@RestController
@RequestMapping("/api/listas-espera")
@RequiredArgsConstructor
public class ListaEsperaController {

    private final ListaEsperaService listaEsperaService;

    // El paciente se inscribe eligiendo especialidad y, si quiere, el medico.
    @PostMapping
    public ResponseEntity<InscribirListaEsperaResponse> inscribir(
            @Valid @RequestBody InscribirListaEsperaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(listaEsperaService.inscribir(request));
    }

    // Lista en orden de registro. Filtros opcionales: ?especialidadId=1&medicoId=2
    @GetMapping
    public ResponseEntity<List<SolicitudListaEsperaResponse>> listar(
            @RequestParam(name = "especialidadId", required = false) Integer especialidadId,
            @RequestParam(name = "medicoId", required = false) Long medicoId) {
        return ResponseEntity.ok(listaEsperaService.listar(especialidadId, medicoId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitudListaEsperaResponse> consultar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(listaEsperaService.consultar(id));
    }

    // El paciente se retira de la lista.
    @DeleteMapping("/{id}")
    public ResponseEntity<MensajeResponse> cancelar(@PathVariable("id") Long id) {
        listaEsperaService.cancelar(id);
        return ResponseEntity.ok(new MensajeResponse("Solicitud retirada de la lista de espera"));
    }

    // Se libero un horario: se ofrece al primer paciente de la lista y se le notifica.
    @PostMapping("/horarios-liberados")
    public ResponseEntity<HorarioLiberadoResponse> registrarHorarioLiberado(
            @Valid @RequestBody HorarioLiberadoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(listaEsperaService.registrarHorarioLiberado(request));
    }

    @GetMapping("/ofertas/{id}")
    public ResponseEntity<OfertaResponse> consultarOferta(@PathVariable("id") Long id) {
        return ResponseEntity.ok(listaEsperaService.consultarOferta(id));
    }

    @PostMapping("/ofertas/{id}/aceptar")
    public ResponseEntity<AceptarOfertaResponse> aceptar(@PathVariable("id") Long id) {
        OfertaResponse oferta = listaEsperaService.aceptar(id);
        return ResponseEntity.ok(new AceptarOfertaResponse(
                "Cita confirmada. El paciente salió de la lista de espera", oferta));
    }

    @PostMapping("/ofertas/{id}/rechazar")
    public ResponseEntity<RechazarOfertaResponse> rechazar(@PathVariable("id") Long id) {
        OfertaResponse siguiente = listaEsperaService.rechazar(id);
        String mensaje = siguiente == null
                ? "Oferta rechazada. No hay más pacientes en espera para este horario"
                : "Oferta rechazada. El horario se ofreció al siguiente paciente";
        return ResponseEntity.ok(new RechazarOfertaResponse(mensaje, siguiente));
    }
}
