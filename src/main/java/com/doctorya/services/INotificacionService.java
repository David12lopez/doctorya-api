package com.doctorya.services;

import com.doctorya.entities.OfertaListaEspera;

public interface INotificacionService {

    String CANAL_EMAIL = "EMAIL";
    String CANAL_SIMULADA = "SIMULADA";

    // Canal que se usara segun la configuracion (EMAIL si hay servidor de correo, si no SIMULADA).
    String canalPrevisto();

    // Devuelve el canal realmente usado; se llama despues del commit de la oferta.
    String notificarHorarioDisponible(OfertaListaEspera oferta);

    // Texto con la informacion del horario y las instrucciones para confirmar (criterio 7).
    String construirMensaje(OfertaListaEspera oferta);
}
