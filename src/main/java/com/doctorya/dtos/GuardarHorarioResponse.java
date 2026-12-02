package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Confirmacion al crear o actualizar un horario de atencion (HU11, criterio 9).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuardarHorarioResponse {

    private String mensaje;
    private HorarioAtencionResponse horario;
}
