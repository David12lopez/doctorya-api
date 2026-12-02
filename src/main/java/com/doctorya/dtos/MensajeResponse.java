package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta simple con un mensaje de confirmacion.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MensajeResponse {

    private String mensaje;
}
