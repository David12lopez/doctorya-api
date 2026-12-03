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

// Una version de un dato medico del paciente (HU09). Actualizar no sobrescribe: crea una version
// nueva y deja la anterior como no vigente, con su fecha y su medico responsable.
@Entity
@Table(name = "registros_medicos")
@Getter
@Setter
@NoArgsConstructor
public class RegistroMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoRegistroMedico tipo;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(name = "version_registro", nullable = false)
    private Integer version;

    // Solo la version mas reciente de cada registro es vigente.
    @Column(nullable = false)
    private boolean vigente;

    // Id de la primera version del registro; null en la primera version.
    @Column(name = "registro_origen_id")
    private Long registroOrigenId;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    // Medico responsable de esta version.
    @ManyToOne(optional = false)
    @JoinColumn(name = "medico_id", nullable = false)
    private Medico medico;
}
