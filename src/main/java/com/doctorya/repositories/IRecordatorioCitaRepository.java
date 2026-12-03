package com.doctorya.repositories;

import com.doctorya.entities.CanalRecordatorio;
import com.doctorya.entities.RecordatorioCita;
import com.doctorya.entities.TipoRecordatorio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IRecordatorioCitaRepository extends JpaRepository<RecordatorioCita, Long> {

    List<RecordatorioCita> findByCita_CitaIdOrderByIdAsc(Long citaId);

    Optional<RecordatorioCita> findByCita_CitaIdAndTipoAndCanal(Long citaId, TipoRecordatorio tipo,
                                                                CanalRecordatorio canal);

    // Citas en el estado indicado que empiezan dentro de la ventana (desde excluido, hasta incluido).
    @Query("""
            select c.citaId from Cita c
            where c.estado.nombre = :estado
              and c.fechaHoraInicio > :desde
              and c.fechaHoraInicio <= :hasta
            order by c.fechaHoraInicio, c.citaId
            """)
    List<Long> idsDeCitasEnVentana(@Param("estado") String estado,
                                   @Param("desde") LocalDateTime desde,
                                   @Param("hasta") LocalDateTime hasta);
}
