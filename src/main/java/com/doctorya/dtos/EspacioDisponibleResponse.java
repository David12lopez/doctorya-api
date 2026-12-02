package com.doctorya.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Un espacio libre para agendar una cita.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EspacioDisponibleResponse {

    private Long medicoId;
    private String medico;
    // Solo vienen cuando la consulta se filtra por especialidad.
    private Integer especialidadId;
    private String especialidad;
    private LocalDateTime inicio;
    private LocalDateTime fin;
}
