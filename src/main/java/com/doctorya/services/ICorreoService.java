package com.doctorya.services;

// Unico punto de envio de correo de la API: lo usan las confirmaciones (HU03), los recordatorios (HU04)
// y los avisos de la lista de espera (HU06). Cada uno decide que hacer si no hay servidor o si falla.
public interface ICorreoService {

    // true si hay servidor de correo configurado (spring.mail.host).
    boolean estaConfigurado();

    // Envia un correo de texto. Lanza una RuntimeException si el servidor falla o no esta configurado.
    void enviar(String destino, String asunto, String cuerpo);
}
