package com.doctorya.services;

import com.doctorya.dtos.ConfirmacionCita;

public interface IConfirmacionCitaService {

    String ENVIADO = "ENVIADO";
    String SIMULADO = "SIMULADO";
    String NO_ENVIADO = "NO_ENVIADO";

    // Envia la confirmacion por correo y por SMS. Un canal que falle no impide el otro.
    void confirmar(ConfirmacionCita datos);

    // Devuelve ENVIADO, SIMULADO (sin servidor de correo) o NO_ENVIADO.
    String enviarCorreo(ConfirmacionCita datos);

    // El SMS es simulado: deja el mensaje en el log. Devuelve SIMULADO o NO_ENVIADO.
    String enviarSms(ConfirmacionCita datos);
}