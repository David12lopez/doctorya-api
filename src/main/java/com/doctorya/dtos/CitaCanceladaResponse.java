package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta al cancelar una cita.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CitaCanceladaResponse {

    private String mensaje;
    private Long citaId;
    private String estado;
}
