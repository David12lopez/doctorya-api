package com.doctorya.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CrearMedicoRequest {

    private String nombres;
    private String apellidos;
    private Integer tipoDocumentoId;
    private String numeroDocumento;
    private String correo;
    private Integer paisTelefonoId;
    private String telefono;
    private String registroMedico;
    private String formacion;
}