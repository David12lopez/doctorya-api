package com.doctorya.repositories;

import com.doctorya.entities.PaisTelefono;
import org.springframework.data.jpa.repository.JpaRepository;

// Permite consultar los paises y sus indicativos.
public interface IPaisTelefonoRepository
        extends JpaRepository<PaisTelefono, Integer> {
}