package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Catalogo de especialidades medicas (HU06).
@Entity
@Table(name = "especialidades")
@Getter
@Setter
@NoArgsConstructor
public class Especialidad {

    // Identificador definido al cargar el catalogo.
    @Id
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;
}
