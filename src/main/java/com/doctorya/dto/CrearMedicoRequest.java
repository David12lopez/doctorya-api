package com.doctorya.dto;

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

    @NotBlank
    @Size(max = 100)
    private String nombres;

    @NotBlank
    @Size(max = 100)
    private String apellidos;

    @NotNull
    @Positive
    private Integer tipoDocumentoId;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9]{5,20}")
    private String numeroDocumento;

    @NotBlank
    @Email
    @Size(max = 254)
    private String correo;

    @NotNull
    @Positive
    private Integer paisTelefonoId;

    @NotBlank
    @Pattern(regexp = "[0-9]{10}")
    private String telefono;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9-]{1,30}")
    private String registroMedico;

    @Size(max = 150)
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
