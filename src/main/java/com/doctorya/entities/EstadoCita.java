package com.doctorya.entities;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="estados_cita") @Getter @Setter @NoArgsConstructor
public class EstadoCita {
    @Id private Integer id;
    @Column(nullable=false, unique=true, length=30) private String nombre;
}
