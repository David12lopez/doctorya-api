package com.doctorya.entities;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;
@Entity
@Table(name="citas", uniqueConstraints=@UniqueConstraint(name="uk_cita_slot",
        columnNames={"medico_id","fecha_hora_inicio","slot_ocupado"}))
@Getter @Setter @NoArgsConstructor
public class Cita {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    @Column(name="id_cita") private Long citaId;
    @ManyToOne(optional=false) @JoinColumn(name="paciente_id", nullable=false)
    private Paciente paciente;
    @ManyToOne(optional=false) @JoinColumn(name="medico_id", nullable=false)
    private Medico medico;
    @ManyToOne(optional=false) @JoinColumn(name="especialidad_id", nullable=false)
    private Especialidad especialidad;
    @Column(name="fecha_hora_inicio", nullable=false) private LocalDateTime fechaHoraInicio;
    // Se conserva la duración que tenía el bloque al reservar.
    @Column(name="duracion_min", nullable=false) private Integer duracionMin;
    @ManyToOne(optional=false) @JoinColumn(name="estado_id", nullable=false)
    private EstadoCita estado;
    // Un espacio reservado vale 1. NULL queda previsto para la cancelación.
    @Column(name="slot_ocupado") private Integer slotOcupado;
}
