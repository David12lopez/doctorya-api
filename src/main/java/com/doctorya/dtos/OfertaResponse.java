package com.doctorya.dtos;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Informacion de un horario ofrecido a un paciente de la lista de espera.
@Data
@NoArgsConstructor
public class OfertaResponse {

    private Long id;
    private Long horarioId;
    private Long solicitudId;
    private String paciente;
    private String especialidad;
    private String medico;
    private LocalDateTime fechaHoraCita;
    private LocalDateTime fechaLimiteRespuesta;
    private String estado;
    private String canalNotificacion;
    // Cita creada al aceptar la oferta; solo viene en la respuesta de aceptar.
    private Long citaId;
}
