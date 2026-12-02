package com.doctorya.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Catalogo de tipos de documento: CC, CE y PP.
@Entity
@Table(name = "tipos_documento")
@Getter
@Setter
@NoArgsConstructor
public class TipoDocumento {

    // Identificador definido al cargar el catalogo.
    @Id
    private Integer id;

    // Sigla unica del tipo de documento.
    @Column(nullable = false, unique = true, length = 2)
    private String sigla;

    // Nombre que se mostrara al consultar un medico.
    @Column(nullable = false, length = 60)
    private String nombre;
}