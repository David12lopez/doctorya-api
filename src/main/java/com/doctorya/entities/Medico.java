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

// Informacion del medico que se almacenara en la base de datos.
@Entity
@Table(
        name = "medicos",
        uniqueConstraints = {
                // Impide repetir la combinacion de tipo y numero de documento.
                @UniqueConstraint(
                        name = "uk_medico_documento",
                        columnNames = {"tipo_documento_id", "numero_documento"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Medico {

    // Identificador generado automaticamente por la base de datos.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // La baja conserva el médico y sus citas; la reactivación usa el mismo ID.
    @Column(nullable = false)
    private boolean activo = true;

    // Datos personales obligatorios.
    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    // Referencia al tipo de documento registrado en el catalogo.
    @ManyToOne(optional = false)
    @JoinColumn(name = "tipo_documento_id", nullable = false)
    private TipoDocumento tipoDocumento;

    // Se almacena como texto para admitir letras y conservar ceros iniciales.
    @Column(name = "numero_documento", nullable = false, length = 20)
    private String numeroDocumento;

    // Correo de contacto.
    @Column(nullable = false, length = 254)
    private String correo;

    // Referencia al pais del que se obtiene el indicativo.
    @ManyToOne(optional = false)
    @JoinColumn(name = "pais_telefono_id", nullable = false)
    private PaisTelefono paisTelefono;

    // Numero nacional, sin incluir el indicativo del pais.
    @Column(nullable = false, length = 10)
    private String telefono;

    // Registro profesional que no puede repetirse entre medicos.
    @Column(
            name = "registro_medico",
            nullable = false,
            unique = true,
            length = 30
    )
    private String registroMedico;

    // Informacion opcional; permite null.
    @Column(length = 150)
    private String formacion;
}