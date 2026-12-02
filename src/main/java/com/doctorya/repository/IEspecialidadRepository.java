package com.doctorya.repository;

import com.doctorya.entity.Especialidad;
import org.springframework.data.jpa.repository.JpaRepository;

// Permite consultar el catalogo de especialidades.
public interface IEspecialidadRepository extends JpaRepository<Especialidad, Integer> {
}
