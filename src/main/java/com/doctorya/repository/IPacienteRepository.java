package com.doctorya.repository;

import com.doctorya.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IPacienteRepository extends JpaRepository<Paciente, Integer> {


    boolean existsByDocumento(String documento);

    boolean existsByEmail(String email);

    boolean existsByDocumentoAndIdNot(String documento, Integer id);

    boolean existsByEmailAndIdNot(String email, Integer id);
}
