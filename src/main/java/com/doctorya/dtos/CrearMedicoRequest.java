package com.doctorya.dtos;

// Validacion de cada tipo de dato
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;


//Datos que va a recibir la API para el registro de medicos.
@Data
@NoArgsConstructor
public class CrearMedicoRequest {

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden superar 100 caracteres")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden superar 100 caracteres")
    private String apellidos;

    @NotNull(message = "El tipo de documento es obligatorio")
    @Positive(message = "El tipo de documento no es válido")
    private Integer tipoDocumentoId;

    @NotBlank(message = "El número de documento es obligatorio")
    @Pattern(regexp = "[A-Za-z0-9]{5,20}", message = "El número de documento debe tener entre 5 y 20 caracteres alfanuméricos")
    private String numeroDocumento;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 254, message = "El correo no puede superar 254 caracteres")
    private String correo;

    @NotNull(message = "El país del teléfono es obligatorio")
    @Positive(message = "El país del teléfono no es válido")
    private Integer paisTelefonoId;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "[0-9]{10}", message = "El teléfono debe tener 10 dígitos")
    private String telefono;

    @NotBlank(message = "El registro médico es obligatorio")
    @Pattern(regexp = "[A-Za-z0-9-]{1,30}", message = "El registro médico solo admite letras, números y guiones (máximo 30 caracteres)")
    private String registroMedico;

    @Size(max = 150, message = "La formación no puede superar 150 caracteres")
    private String formacion;

    // Limpieza de espacios al asignar los campos de texto.
    public void setNombres(String nombres) {
        this.nombres = limpiarTexto(nombres);
    }

    public void setApellidos(String apellidos) {
        this.apellidos = limpiarTexto(apellidos);
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = limpiarTexto(numeroDocumento);
    }

    public void setCorreo(String correo) {
        this.correo = limpiarTexto(correo);
    }

    public void setTelefono(String telefono) {
        this.telefono = limpiarTexto(telefono);
    }

    public void setRegistroMedico(String registroMedico) {
        this.registroMedico = limpiarTexto(registroMedico);
    }

    // Recibe informacion del campo formacion, limpia espacios y deja null cuando viene vacio.
    public void setFormacion(String formacion) {
        String texto = limpiarTexto(formacion);
        this.formacion = texto == null || texto.isEmpty() ? null : texto;
    }

    private String limpiarTexto(String texto) {
        return texto == null ? null : texto.strip();
    }
}
