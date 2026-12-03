package com.doctorya.entities.acceso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Catalogo cerrado de permisos. Cada codigo debe ser comprobado por el codigo que protege la funcionalidad.
@Entity
@Table(name = "permisos")
@Getter
@Setter
@NoArgsConstructor
public class Permiso {

    @Id
    private Integer id;

    @Column(nullable = false, unique = true, length = 60)
    private String codigo;

    @Column(length = 200)
    private String descripcion;
}
