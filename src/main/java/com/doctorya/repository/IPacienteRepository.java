package com.doctorya.repository;

import com.doctorya.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IPacienteRepository extends JpaRepository<Paciente, Integer> {

    boolean existsByTipoDocumento_IdAndDocumento(Integer tipoDocumentoId, String documento);

    boolean existsByTipoDocumento_IdAndDocumentoAndIdNot(Integer tipoDocumentoId, String documento, Integer id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Integer id);
}
