package com.doctorya.repositories.acceso;

import com.doctorya.entities.acceso.AuditoriaPermisos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface IAuditoriaPermisosRepository extends JpaRepository<AuditoriaPermisos, Long> {

    // Cada filtro es opcional; "hasta" es exclusivo.
    @Query("""
            select a from AuditoriaPermisos a
            where (:medicoId is null or a.medicoId = :medicoId)
              and (:desde is null or a.fecha >= :desde)
              and (:hasta is null or a.fecha < :hasta)
            order by a.fecha desc, a.id desc
            """)
    List<AuditoriaPermisos> buscar(
            @Param("medicoId") Long medicoId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);
}
