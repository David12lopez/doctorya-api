package com.doctorya.dtos;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Paciente tal como lo devuelve la API (misma forma que antes de separar la entidad del contrato).
public record PacienteResponse(
        Integer id,
        String nombres,
        String apellidos,
        TipoDocumentoResponse tipoDocumento,
        String documento,
        LocalDate fechaNacimiento,
        String telefono,
        String email,
        String direccion,
        boolean activo,
        LocalDateTime fechaBaja) {
}
