package com.doctorya.repositories.acceso;

import com.doctorya.entities.acceso.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IPermisoRepository extends JpaRepository<Permiso, Integer> {
}
