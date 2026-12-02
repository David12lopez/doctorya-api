package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MedicoResponse {

    // Datos que devuelve la API al consultar un medico.
    private Long id;
    private String nombres;
    private String apellidos;
    private String tipoDocumento;
    private String numeroDocumento;
    private String correo;
    private String paisTelefono;
    private String indicativoPais;
    private String telefono;
    private String registroMedico;
    private String formacion;
}