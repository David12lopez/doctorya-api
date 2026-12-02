package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Resultado de registrar un horario liberado.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HorarioLiberadoResponse {

    private String mensaje;
    private Long horarioId;
    private String estadoHorario;
    // Oferta enviada al primer paciente de la lista; null si no hay pacientes en espera.
    private OfertaResponse oferta;
}
