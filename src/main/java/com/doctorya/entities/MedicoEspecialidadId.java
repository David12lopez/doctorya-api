package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

// Llave compuesta de la relacion entre un medico y una especialidad.
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MedicoEspecialidadId implements Serializable {

    @Column(name = "medico_id")
    private Long medicoId;

    @Column(name = "especialidad_id")
    private Integer especialidadId;
}
