package com.doctorya.repositories.acceso;

import com.doctorya.entities.acceso.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IRolRepository extends JpaRepository<Rol, Integer> {
}
