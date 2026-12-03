package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Confirmacion al registrar o actualizar informacion medica (HU09, criterio 10).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuardarRegistroMedicoResponse {

    private String mensaje;
    private RegistroMedicoResponse registro;
}
