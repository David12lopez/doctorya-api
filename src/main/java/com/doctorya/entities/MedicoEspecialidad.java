package com.doctorya.entities;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

// Especialidad asignada a un medico (HU11).
@Entity
@Table(name = "medico_especialidad")
@Getter
@Setter
@NoArgsConstructor
public class MedicoEspecialidad {

    @EmbeddedId
    private MedicoEspecialidadId id = new MedicoEspecialidadId();

    // Al eliminar al medico se eliminan sus especialidades asignadas.
    @MapsId("medicoId")
    @ManyToOne(optional = false)
    @JoinColumn(name = "medico_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Medico medico;

    @MapsId("especialidadId")
    @ManyToOne(optional = false)
    @JoinColumn(name = "especialidad_id")
    private Especialidad especialidad;

    public MedicoEspecialidad(Medico medico, Especialidad especialidad) {
        this.medico = medico;
        this.especialidad = especialidad;
    }
}
