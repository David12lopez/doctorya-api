package com.doctorya.repositories;

import com.doctorya.entities.Medico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IMedicoRepository extends JpaRepository<Medico, Long> {

    boolean existsByTipoDocumento_IdAndNumeroDocumento(Integer tipoDocumentoId, String numeroDocumento);
    boolean existsByRegistroMedico(String registroMedico);

    // Al editar se excluye al propio medico de la busqueda de duplicados.
    boolean existsByTipoDocumento_IdAndNumeroDocumentoAndIdNot(
            Integer tipoDocumentoId, String numeroDocumento, Long id);
    boolean existsByRegistroMedicoAndIdNot(String registroMedico, Long id);
}
