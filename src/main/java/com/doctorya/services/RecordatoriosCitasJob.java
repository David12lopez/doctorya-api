package com.doctorya.services;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Revisa periodicamente las citas proximas y envia los recordatorios pendientes (HU04, criterio 1).
@Component
@RequiredArgsConstructor
public class RecordatoriosCitasJob {

    private final IRecordatorioCitaService recordatorioService;

    @Scheduled(
            initialDelayString = "${recordatorios.revision-ms:300000}",
            fixedDelayString = "${recordatorios.revision-ms:300000}")
    public void revisar() {
        recordatorioService.procesarPendientes();
    }
}
