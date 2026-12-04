package com.doctorya.repositories.asistencia;

import com.doctorya.entities.Cita;
import com.doctorya.entities.TipoEstadoCita;
import com.doctorya.entities.asistencia.Asistencia;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IAsistenciaRepository extends JpaRepository<Asistencia, Long> {

    boolean existsByCita_CitaId(Long citaId);

    List<Asistencia> findByCita_CitaIdIn(Collection<Long> citaIds);

    // Bloquea la cita hasta el fin de la transaccion: dos registros simultaneos de la misma cita se serializan.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cita c where c.citaId = :citaId")
    Optional<Cita> bloquearCita(@Param("citaId") Long citaId);

    // Citas de un medico en un rango [desde, hasta), sin las canceladas, de la mas temprana a la mas tardia.
    @Query("""
            select c from Cita c join fetch c.paciente join fetch c.especialidad join fetch c.estado
            where c.medico.id = :medicoId and c.fechaHoraInicio >= :desde and c.fechaHoraInicio < :hasta
              and c.estado.nombre <> :excluido
            order by c.fechaHoraInicio asc""")
    List<Cita> citasDelMedicoSinEstado(@Param("medicoId") Long medicoId, @Param("desde") LocalDateTime desde,
                                       @Param("hasta") LocalDateTime hasta, @Param("excluido") String excluido);

    default List<Cita> citasDelMedico(Long medicoId, LocalDateTime desde, LocalDateTime hasta) {
        return citasDelMedicoSinEstado(medicoId, desde, hasta, TipoEstadoCita.CANCELADA.getNombre());
    }
}
