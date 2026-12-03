package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// Respuesta al guardar el perfil (HU08, criterios 7 y 10): mensaje de confirmacion,
// campos que cambiaron y el perfil ya actualizado.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PerfilActualizadoResponse {

    private String mensaje;
    private List<String> camposActualizados;
    private PerfilPacienteResponse perfil;
}
