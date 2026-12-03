package com.doctorya.repositories;

import com.doctorya.entities.RegistroMedico;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IRegistroMedicoRepository extends JpaRepository<RegistroMedico, Long> {

    List<RegistroMedico> findByPaciente_IdAndVigenteTrueOrderByTipoAscIdAsc(Integer pacienteId);

    Optional<RegistroMedico> findByIdAndPaciente_Id(Long id, Integer pacienteId);

    // Todas las versiones de un registro: la primera (id) y las que apuntan a ella.
    List<RegistroMedico> findByIdOrRegistroOrigenIdOrderByVersionAsc(Long id, Long registroOrigenId);

    // Bloquea la fila hasta terminar la transaccion: dos actualizaciones a la vez no crean dos versiones vigentes.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RegistroMedico r where r.id = :id and r.paciente.id = :pacienteId")
    Optional<RegistroMedico> buscarParaActualizar(@Param("id") Long id, @Param("pacienteId") Integer pacienteId);
}
