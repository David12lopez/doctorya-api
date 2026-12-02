package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Catalogo de paises e indicativos telefonicos.
@Entity
@Table(name = "paises_telefono")
@Getter
@Setter
@NoArgsConstructor
public class PaisTelefono {

    // Identificador definido al cargar el catalogo.
    @Id
    private Integer id;

    // Nombre del pais.
    @Column(nullable = false, length = 100)
    private String nombre;

    // Indicativo con el signo +, por ejemplo: +57.
    @Column(name = "indicativo_pais", nullable = false, length = 5)
    private String indicativoPais;
}