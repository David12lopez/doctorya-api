package com.doctorya.repository;

import com.doctorya.entity.PaisTelefono;
import org.springframework.data.jpa.repository.JpaRepository;

// Permite consultar los paises y sus indicativos.
public interface PaisTelefonoRepository
        extends JpaRepository<PaisTelefono, Integer> {
}