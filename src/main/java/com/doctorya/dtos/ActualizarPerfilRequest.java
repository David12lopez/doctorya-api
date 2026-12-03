package com.doctorya.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Datos que el paciente puede modificar de su perfil (HU08, criterio 2).
// El tipo y numero de documento y la fecha de nacimiento no se editan desde el perfil.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActualizarPerfilRequest {

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden superar 100 caracteres")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden superar 100 caracteres")
    private String apellidos;

    // Exige usuario, @ y dominio con extension (criterio 5); @Email aceptaria "ana@correo".
    @NotBlank(message = "El email es obligatorio")
    @Size(max = 100, message = "El email no puede superar 100 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
            message = "El email no tiene un formato válido")
    private String email;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "\\d{7,10}", message = "El teléfono debe tener entre 7 y 10 dígitos")
    private String telefono;

    // Opcional, como en el registro del paciente (HU07).
    @Size(max = 150, message = "La dirección no puede superar 150 caracteres")
    private String direccion;
}
