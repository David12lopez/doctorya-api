package com.doctorya.entities.acceso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Rol y estado de acceso de un profesional. Vive aparte para no modificar la entidad Medico.
@Entity
@Table(name = "acceso_medico")
@Getter
@Setter
@NoArgsConstructor
public class AccesoMedico {

    // Es el mismo id del medico; la llave foranea se declara en el SQL.
    @Id
    @Column(name = "medico_id")
    private Long medicoId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;
}
