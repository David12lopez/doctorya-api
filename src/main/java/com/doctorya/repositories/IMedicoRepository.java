package com.doctorya.repositories;

import com.doctorya.entities.Medico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface IMedicoRepository extends JpaRepository<Medico, Long> {

    List<Medico> findByActivoTrueOrderByIdAsc();
    Optional<Medico> findByIdAndActivoTrue(Long id);
    boolean existsByIdAndActivoTrue(Long id);

    // La baja y la reserva se coordinan sobre el mismo médico.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Medico m where m.id = :id")
    Optional<Medico> bloquearPorId(@Param("id") Long id);

    boolean existsByTipoDocumento_IdAndNumeroDocumento(Integer tipoDocumentoId, String numeroDocumento);
    boolean existsByRegistroMedico(String registroMedico);
    Optional<Medico> findFirstByCorreoIgnoreCaseAndIdNotOrderByIdAsc(String correo, Long id);
    Optional<Medico> findFirstByRegistroMedicoAndIdNotOrderByIdAsc(String registroMedico, Long id);

    // Al editar se excluye al propio medico de la busqueda de duplicados.
    boolean existsByTipoDocumento_IdAndNumeroDocumentoAndIdNot(
            Integer tipoDocumentoId, String numeroDocumento, Long id);
    boolean existsByRegistroMedicoAndIdNot(String registroMedico, Long id);
}