package com.doctorya.acceso.repository;

import com.doctorya.acceso.entity.AccesoMedico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccesoMedicoRepository extends JpaRepository<AccesoMedico, Long> {

    // Administradores con acceso activo, para la regla del ultimo administrador.
    long countByRol_NombreAndActivoTrue(String nombreRol);

    boolean existsByMedicoIdAndRol_NombreAndActivoTrue(Long medicoId, String nombreRol);
}
