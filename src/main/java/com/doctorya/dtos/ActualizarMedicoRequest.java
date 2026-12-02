package com.doctorya.dtos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

@Getter
public class ActualizarMedicoRequest {

    // Un campo ausente se conserva; uno enviado como null se valida o se limpia.
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    private final Set<String> camposPresentes = new HashSet<>();

    private String nombres;
    private String apellidos;
    private Integer tipoDocumentoId;
    private String numeroDocumento;
    private String correo;
    private Integer paisTelefonoId;
    private String telefono;
    private String registroMedico;
    private String formacion;

    public boolean contiene(String campo) {
        return camposPresentes.contains(campo);
    }

    public void setNombres(String nombres) {
        camposPresentes.add("nombres");
        this.nombres = nombres;
    }

    public void setApellidos(String apellidos) {
        camposPresentes.add("apellidos");
        this.apellidos = apellidos;
    }

    public void setTipoDocumentoId(Integer tipoDocumentoId) {
        camposPresentes.add("tipoDocumentoId");
        this.tipoDocumentoId = tipoDocumentoId;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        camposPresentes.add("numeroDocumento");
        this.numeroDocumento = numeroDocumento;
    }

    public void setCorreo(String correo) {
        camposPresentes.add("correo");
        this.correo = correo;
    }

    public void setPaisTelefonoId(Integer paisTelefonoId) {
        camposPresentes.add("paisTelefonoId");
        this.paisTelefonoId = paisTelefonoId;
    }

    public void setTelefono(String telefono) {
        camposPresentes.add("telefono");
        this.telefono = telefono;
    }

    public void setRegistroMedico(String registroMedico) {
        camposPresentes.add("registroMedico");
        this.registroMedico = registroMedico;
    }

    public void setFormacion(String formacion) {
        camposPresentes.add("formacion");
        this.formacion = formacion;
    }

}
