package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistroMedicoResponse {

    private Long id;
    private Integer pacienteId;
    private String tipo;
    private String descripcion;
    private Integer version;
    private boolean vigente;
    private LocalDateTime fechaRegistro;
    // Medico responsable de esta version (HU09, criterio 5).
    private Long medicoId;
    private String medico;
}
