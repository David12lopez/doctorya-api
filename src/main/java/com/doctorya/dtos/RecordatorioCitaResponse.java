package com.doctorya.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Un recordatorio registrado para una cita (HU04).
@Data
@NoArgsConstructor
public class RecordatorioCitaResponse {

    private Long id;
    private Long citaId;
    private String tipo;
    private String canal;
    private String estado;
    private String destino;
    private String contenido;
    private String detalleError;
    private int intentos;
    private LocalDateTime fechaRegistro;
}
