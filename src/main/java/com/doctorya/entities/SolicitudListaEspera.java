package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Inscripcion de un paciente en la lista de espera de una especialidad (HU06).
@Entity
@Table(name = "lista_espera")
@Getter
@Setter
@NoArgsConstructor
public class SolicitudListaEspera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "especialidad_id", nullable = false)
    private Especialidad especialidad;

    // Opcional: si es null, sirve cualquier medico de la especialidad.
    @ManyToOne
    @JoinColumn(name = "medico_id")
    private Medico medico;

    // Define el orden de atencion de la lista (primero en llegar, primero en ser atendido).
    @Column(name = "fecha_inscripcion", nullable = false)
    private LocalDateTime fechaInscripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    // Fecha en que el paciente salio de la lista (asignada o cancelada).
    @Column(name = "fecha_retiro")
    private LocalDateTime fechaRetiro;
}
