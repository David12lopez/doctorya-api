package com.doctorya.repository.acceso;

import com.doctorya.entity.acceso.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermisoRepository extends JpaRepository<Permiso, Integer> {
}
