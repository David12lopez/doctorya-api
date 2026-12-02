package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalTime;

// Bloque de atencion semanal de un medico (HU11). Se repite todas las semanas en el dia indicado.
@Entity
@Table(name = "horarios_atencion")
@Getter
@Setter
@NoArgsConstructor
public class HorarioAtencion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Al eliminar al medico se eliminan sus horarios.
    @ManyToOne(optional = false)
    @JoinColumn(name = "medico_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Medico medico;

    // 1 = lunes ... 7 = domingo (igual que java.time.DayOfWeek).
    @Column(name = "dia_semana", nullable = false)
    private Integer diaSemana;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    // Duracion de cada cita dentro del bloque.
    @Column(name = "duracion_cita_min", nullable = false)
    private Integer duracionCitaMin;
}
