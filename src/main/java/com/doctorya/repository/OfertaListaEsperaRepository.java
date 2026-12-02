package com.doctorya.repository;

import com.doctorya.entity.EstadoOferta;
import com.doctorya.entity.OfertaListaEspera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OfertaListaEsperaRepository extends JpaRepository<OfertaListaEspera, Long> {

    // Ofertas sin respuesta cuyo plazo ya termino (criterio 9).
    List<OfertaListaEspera> findByEstadoAndFechaLimiteBefore(EstadoOferta estado, LocalDateTime fecha);

    // Oferta pendiente de una solicitud, si la tiene.
    Optional<OfertaListaEspera> findFirstBySolicitud_IdAndEstado(Long solicitudId, EstadoOferta estado);

    List<OfertaListaEspera> findByHorario_IdOrderByIdAsc(Long horarioId);

    // Borra las ofertas ligadas a las solicitudes de un paciente (al eliminar al paciente).
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from OfertaListaEspera o
            where o.solicitud.id in (
                select s.id from SolicitudListaEspera s where s.paciente.id = :pacienteId)
            """)
    void eliminarPorPaciente(@Param("pacienteId") Integer pacienteId);
}
