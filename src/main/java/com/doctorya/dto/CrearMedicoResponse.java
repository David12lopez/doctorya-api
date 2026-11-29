package com.doctorya.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrearMedicoResponse {

    private String mensaje;
    private Integer id;
    private String nombre;
}