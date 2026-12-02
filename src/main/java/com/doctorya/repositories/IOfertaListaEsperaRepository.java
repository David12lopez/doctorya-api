package com.doctorya.repositories;

import com.doctorya.entities.EstadoOferta;
import com.doctorya.entities.OfertaListaEspera;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IOfertaListaEsperaRepository extends JpaRepository<OfertaListaEspera, Long> {

    // Ofertas sin respuesta cuyo plazo ya termino (criterio 9).
    List<OfertaListaEspera> findByEstadoAndFechaLimiteBefore(EstadoOferta estado, LocalDateTime fecha);

    // Oferta pendiente de una solicitud, si la tiene.
    Optional<OfertaListaEspera> findFirstBySolicitud_IdAndEstado(Long solicitudId, EstadoOferta estado);

    List<OfertaListaEspera> findByHorario_IdOrderByIdAsc(Long horarioId);
}
