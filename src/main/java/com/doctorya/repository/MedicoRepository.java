package com.doctorya.repository;

import com.doctorya.entity.Medico;
import org.springframework.data.jpa.repository.JpaRepository;

// Permite guardar y consultar medicos.
public interface MedicoRepository extends JpaRepository<Medico, Long> {

    // Comprueba si ya existe la combinacion de tipo y numero de documento.
    boolean existsByTipoDocumento_IdAndNumeroDocumento(
            Integer tipoDocumentoId,
            String numeroDocumento
    );

    // Comprueba si otro medico tiene el mismo registro profesional.
    boolean existsByRegistroMedico(String registroMedico);
}