package com.doctorya.entities.asistencia;

import com.doctorya.entities.Cita;
import com.doctorya.entities.Medico;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Registro de asistencia de una cita (HU05). Hay como maximo uno por cita.
@Entity
@Table(name = "asistencias", uniqueConstraints = @UniqueConstraint(name = "uk_asistencia_cita", columnNames = "cita_id"))
@Getter
@Setter
@NoArgsConstructor
public class Asistencia {

    public static final String ASISTIO = "ASISTIO";
    public static final String NO_ASISTIO = "NO_ASISTIO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cita_id", nullable = false)
    private Cita cita;

    @Column(name = "resultado", nullable = false, length = 15)
    private String resultado;

    // Medico que registro la asistencia.
    @ManyToOne(optional = false)
    @JoinColumn(name = "registrado_por", nullable = false)
    private Medico registradoPor;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "observacion", length = 255)
    private String observacion;
}
