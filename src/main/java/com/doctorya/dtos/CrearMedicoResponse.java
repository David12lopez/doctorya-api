package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrearMedicoResponse {

    // Respuesta que devuelve la API despues de registrar un medico.
    private String mensaje;
    private Long id;
    private String nombre;
}