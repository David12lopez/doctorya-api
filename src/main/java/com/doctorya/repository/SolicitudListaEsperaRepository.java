package com.doctorya.repository;

import com.doctorya.entity.EstadoSolicitud;
import com.doctorya.entity.SolicitudListaEspera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SolicitudListaEsperaRepository extends JpaRepository<SolicitudListaEspera, Long> {

    // Indica si el paciente sigue dentro de alguna lista de espera.
    boolean existsByPaciente_IdAndEstadoIn(Integer pacienteId, Collection<EstadoSolicitud> estados);

    // Borra todo el historial de solicitudes de un paciente (al eliminar al paciente).
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from SolicitudListaEspera s where s.paciente.id = :pacienteId")
    void eliminarPorPaciente(@Param("pacienteId") Integer pacienteId);

    // Solicitudes activas de un paciente, para evitar inscripciones repetidas.
    List<SolicitudListaEspera> findByPaciente_IdAndEstadoIn(Integer pacienteId, Collection<EstadoSolicitud> estados);

    // Lista ordenada por orden de registro (criterio 4).
    List<SolicitudListaEspera> findByEstadoInOrderByFechaInscripcionAscIdAsc(Collection<EstadoSolicitud> estados);

    List<SolicitudListaEspera> findByEspecialidad_IdAndEstadoInOrderByFechaInscripcionAscIdAsc(
            Integer especialidadId, Collection<EstadoSolicitud> estados);

    // Pacientes en espera que sirven para un horario liberado (criterio 5):
    // misma especialidad, mismo medico o sin medico preferido, y que aun
    // no hayan recibido este horario. Se ordenan por orden de registro.
    @Query("""
            select s from SolicitudListaEspera s
            where s.estado = com.doctorya.entity.EstadoSolicitud.EN_ESPERA
              and s.especialidad.id = :especialidadId
              and (s.medico is null or s.medico.id = :medicoId)
              and not exists (
                  select o.id from OfertaListaEspera o
                  where o.horario.id = :horarioId and o.solicitud.id = s.id)
            order by s.fechaInscripcion asc, s.id asc
            """)
    List<SolicitudListaEspera> buscarCandidatos(@Param("especialidadId") Integer especialidadId,
                                                @Param("medicoId") Long medicoId,
                                                @Param("horarioId") Long horarioId);
}
