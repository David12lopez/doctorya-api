package com.doctorya.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

// Datos con los que se crea (POST) o se reemplaza (PUT) un paciente. El id, el estado activo y la fecha de baja
// no se reciben: los define el servicio.
@Data
@NoArgsConstructor
public class PacienteRequest {

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden superar 100 caracteres")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden superar 100 caracteres")
    private String apellidos;

    @NotNull(message = "El tipo de documento es obligatorio")
    private TipoDocumentoReferencia tipoDocumento;

    @NotBlank(message = "El documento es obligatorio")
    @Pattern(regexp = "[A-Za-z0-9]{6,12}", message = "El documento debe tener entre 6 y 12 caracteres alfanuméricos")
    private String documento;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento debe ser una fecha pasada")
    private LocalDate fechaNacimiento;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "\\d{7,10}", message = "El teléfono debe tener entre 7 y 10 dígitos")
    private String telefono;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no tiene un formato válido")
    private String email;

    @Size(max = 150, message = "La dirección no puede superar 150 caracteres")
    private String direccion;
}
