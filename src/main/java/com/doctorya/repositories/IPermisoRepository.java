package com.doctorya.repositories;

import com.doctorya.entities.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IPermisoRepository extends JpaRepository<Permiso, Integer> {
}
