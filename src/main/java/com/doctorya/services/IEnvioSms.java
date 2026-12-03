package com.doctorya.services;

// Envio de mensajes SMS. Mientras no haya un proveedor contratado se usa la implementacion
// simulada de SmsConfig, que deja el mensaje en el log. Para usar un proveedor real basta con
// declarar un bean que implemente esta interfaz.
public interface IEnvioSms {

    // Lanza una excepcion si el proveedor rechaza el mensaje.
    void enviar(String telefono, String texto);

    // true si el mensaje no sale realmente (solo queda en el log).
    boolean esSimulado();
}
