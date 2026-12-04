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
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Registro de cada recordatorio enviado (o intentado) por cita, canal y tipo (HU04).
// La restriccion unica evita que un mismo recordatorio se envie dos veces.
@Entity
@Table(name = "recordatorios_cita", uniqueConstraints = @UniqueConstraint(
        name = "uk_recordatorio_cita_tipo_canal", columnNames = {"cita_id", "tipo", "canal"}))
@Data
@NoArgsConstructor
public class RecordatorioCita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cita_id", nullable = false)
    private Cita cita;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoRecordatorio tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal", nullable = false, length = 10)
    private CanalRecordatorio canal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoRecordatorio estado;

    // Correo o telefono al que se envio.
    @Column(name = "destino", length = 254)
    private String destino;

    // Texto enviado al paciente.
    @Column(name = "contenido", length = 1000)
    private String contenido;

    // Motivo del fallo, para revisarlo (criterio 7).
    @Column(name = "detalle_error", length = 500)
    private String detalleError;

    @Column(name = "intentos", nullable = false)
    private int intentos;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;
}
