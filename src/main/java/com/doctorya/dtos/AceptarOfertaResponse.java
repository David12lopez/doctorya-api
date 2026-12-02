package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta al aceptar una oferta de la lista de espera (HU06).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AceptarOfertaResponse {

    private String mensaje;
    private OfertaResponse oferta;
}
