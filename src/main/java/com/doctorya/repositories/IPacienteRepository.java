package com.doctorya.repositories;

import com.doctorya.entities.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IPacienteRepository extends JpaRepository<Paciente, Integer> {

    List<Paciente> findByActivoTrue();

    Optional<Paciente> findByIdAndActivoTrue(Integer id);

    // Incluyen a los pacientes dados de baja: la unicidad aplica sobre toda la tabla.
    Optional<Paciente> findByTipoDocumento_IdAndDocumento(Integer tipoDocumentoId, String documento);

    Optional<Paciente> findByEmail(String email);
}
