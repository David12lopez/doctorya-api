package com.doctorya.service;

import com.doctorya.entity.OfertaListaEspera;

public interface INotificacionService {

    String CANAL_EMAIL = "EMAIL";
    String CANAL_SIMULADA = "SIMULADA";

    // Devuelve el canal usado para dejarlo registrado en la oferta.
    String notificarHorarioDisponible(OfertaListaEspera oferta);

    // Texto con la informacion del horario y las instrucciones para confirmar (criterio 7).
    String construirMensaje(OfertaListaEspera oferta);
}
