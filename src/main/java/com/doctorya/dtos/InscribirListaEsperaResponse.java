package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta despues de inscribir a un paciente en la lista de espera.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InscribirListaEsperaResponse {

    private String mensaje;
    private Long id;
    private Integer posicion;
}
