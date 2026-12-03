package com.doctorya.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

// Perfil del paciente tal como lo consulta el propio paciente (HU08).
@Data
@NoArgsConstructor
public class PerfilPacienteResponse {

    private Integer id;
    private String nombres;
    private String apellidos;
    private String tipoDocumento;
    private String documento;
    private LocalDate fechaNacimiento;
    private String email;
    private String telefono;
    private String direccion;
}
