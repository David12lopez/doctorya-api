package com.doctorya.services.impl;

import com.doctorya.repositories.IOfertaListaEsperaRepository;
import com.doctorya.services.INotificacionService;
import com.doctorya.services.OfertaListaEsperaCreada;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Avisa al paciente despues de que la oferta quedo confirmada en la base de datos: si la
// transaccion se revierte no sale ningun correo, y un fallo del correo no revierte la oferta.
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvioOfertaListaEspera {

    private final IOfertaListaEsperaRepository ofertaRepository;
    private final INotificacionService notificacionService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enviar(OfertaListaEsperaCreada evento) {
        ofertaRepository.findById(evento.ofertaId()).ifPresent(oferta -> {
            try {
                String canal = notificacionService.notificarHorarioDisponible(oferta);
                if (!canal.equals(oferta.getCanalNotificacion())) {
                    oferta.setCanalNotificacion(canal);
                    ofertaRepository.save(oferta);
                }
            } catch (RuntimeException e) {
                log.error("No se pudo avisar de la oferta {}", evento.ofertaId(), e);
            }
        });
    }
}
