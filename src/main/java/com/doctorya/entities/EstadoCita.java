package com.doctorya.entities;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Entity @Table(name="estados_cita") @Getter @Setter @NoArgsConstructor
public class EstadoCita {
    @Id private Integer id;
    @Column(nullable=false, unique=true, length=30) private String nombre;
}
