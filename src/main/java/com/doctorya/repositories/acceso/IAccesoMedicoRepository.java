package com.doctorya.repositories.acceso;

import com.doctorya.entities.acceso.AccesoMedico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IAccesoMedicoRepository extends JpaRepository<AccesoMedico, Long> {

    // Administradores con acceso activo, para la regla del ultimo administrador.
    long countByRol_NombreAndActivoTrue(String nombreRol);

    boolean existsByMedicoIdAndRol_NombreAndActivoTrue(Long medicoId, String nombreRol);
}
