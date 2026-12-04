package com.doctorya.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

// Cambios parciales de un paciente (PATCH): solo se modifican los campos que llegan. Las reglas de cada campo
// se validan sobre el paciente ya modificado, no aqui.
@Data
@NoArgsConstructor
public class PacienteParcialRequest {

    private String nombres;
    private String apellidos;
    private TipoDocumentoReferencia tipoDocumento;
    private String documento;
    private LocalDate fechaNacimiento;
    private String telefono;
    private String email;
    private String direccion;
}
