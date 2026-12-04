package com.doctorya.controllers;

import com.doctorya.dtos.AceptarOfertaResponse;
import com.doctorya.dtos.HorarioLiberadoRequest;
import com.doctorya.dtos.HorarioLiberadoResponse;
import com.doctorya.dtos.InscribirListaEsperaRequest;
import com.doctorya.dtos.InscribirListaEsperaResponse;
import com.doctorya.dtos.MensajeResponse;
import com.doctorya.dtos.OfertaResponse;
import com.doctorya.dtos.RechazarOfertaResponse;
import com.doctorya.dtos.SolicitudListaEsperaResponse;
import com.doctorya.services.IListaEsperaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import com.doctorya.exception.ConflictoException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Endpoints de la HU06 - Gestionar listas de espera de citas medicas.
@RestController
@RequestMapping("/listas-espera")
@RequiredArgsConstructor
public class ListaEsperaController {

    private final IListaEsperaService listaEsperaService;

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
        if (!"ACEPTADA".equals(oferta.getEstado())) {
            throw new ConflictoException("El horario ya no está disponible. Sigue en la lista de espera");
        }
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
