package com.doctorya.repository.acceso;

import com.doctorya.entity.acceso.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolRepository extends JpaRepository<Rol, Integer> {
}
