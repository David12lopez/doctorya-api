package com.doctorya.repositories;

import com.doctorya.entities.EstadoOferta;
import com.doctorya.entities.OfertaListaEspera;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IOfertaListaEsperaRepository extends JpaRepository<OfertaListaEspera, Long> {

    // Ofertas sin respuesta cuyo plazo ya termino (criterio 9). Se bloquean para que el job de
    // vencimiento no choque con una respuesta del paciente que llega al mismo tiempo.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OfertaListaEspera> findByEstadoAndFechaLimiteBefore(EstadoOferta estado, LocalDateTime fecha);

    // Oferta pendiente de una solicitud, si la tiene.
    Optional<OfertaListaEspera> findFirstBySolicitud_IdAndEstado(Long solicitudId, EstadoOferta estado);

    List<OfertaListaEspera> findByHorario_IdOrderByIdAsc(Long horarioId);

    // Oferta bloqueada para escritura: se usa al aceptarla o rechazarla.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OfertaListaEspera o where o.id = :id")
    Optional<OfertaListaEspera> buscarParaActualizar(@Param("id") Long id);
}
