package com.doctorya.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Datos de una solicitud en la lista de espera que devuelve la API.
@Data
@NoArgsConstructor
public class SolicitudListaEsperaResponse {

    private Long id;
    private Integer pacienteId;
    private String paciente;
    private String documentoPaciente;
    private Integer especialidadId;
    private String especialidad;
    private Long medicoId;
    // "Cualquier médico" cuando el paciente no eligio uno.
    private String medico;
    private LocalDateTime fechaInscripcion;
    private String estado;
    // Lugar en la fila; null cuando la solicitud ya no esta activa.
    private Integer posicion;
    private LocalDateTime fechaRetiro;
}
