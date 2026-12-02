package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta al rechazar una oferta; trae la nueva oferta si el horario paso al siguiente paciente (HU06).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RechazarOfertaResponse {

    private String mensaje;
    // null cuando ya no hay mas pacientes en espera para ese horario.
    private OfertaResponse siguienteOferta;
}
