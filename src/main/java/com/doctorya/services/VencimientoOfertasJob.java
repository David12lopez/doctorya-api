package com.doctorya.services;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Revisa periodicamente las ofertas sin respuesta y pasa el horario al siguiente paciente (criterio 9).
@Component
@RequiredArgsConstructor
public class VencimientoOfertasJob {

    private final IListaEsperaService listaEsperaService;

    @Scheduled(
            initialDelayString = "${listaespera.revision-vencidas-ms:60000}",
            fixedDelayString = "${listaespera.revision-vencidas-ms:60000}")
    public void revisar() {
        listaEsperaService.procesarOfertasVencidas();
    }
}
