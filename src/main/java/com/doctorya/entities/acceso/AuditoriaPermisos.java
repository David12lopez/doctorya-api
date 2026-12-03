package com.doctorya.entities.acceso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Historial de cambios de permisos. Solo se inserta; nunca se edita ni se borra.
// No tiene llaves foraneas para conservar el historial aunque el medico se elimine.
@Entity
@Table(name = "auditoria_permisos")
@Getter
@Setter
@NoArgsConstructor
public class AuditoriaPermisos {

    public static final String TIPO_ROL = "ROL";
    public static final String TIPO_ACCESO = "ACCESO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // Null solo cuando se asigna el primer administrador de la plataforma.
    @Column(name = "administrador_id")
    private Long administradorId;

    @Column(name = "medico_id", nullable = false)
    private Long medicoId;

    @Column(name = "tipo_cambio", nullable = false, length = 20)
    private String tipoCambio;

    @Column(name = "valor_anterior", length = 100)
    private String valorAnterior;

    @Column(name = "valor_nuevo", length = 100)
    private String valorNuevo;
}
