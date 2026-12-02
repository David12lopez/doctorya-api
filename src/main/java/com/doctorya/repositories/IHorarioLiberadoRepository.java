package com.doctorya.repositories;

import com.doctorya.entities.EstadoHorario;
import com.doctorya.entities.HorarioLiberado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface IHorarioLiberadoRepository extends JpaRepository<HorarioLiberado, Long> {

    // Evita registrar dos veces el mismo horario de un medico mientras siga vigente.
    boolean existsByMedico_IdAndFechaHoraAndEstadoIn(Long medicoId, LocalDateTime fechaHora,
                                                     Collection<EstadoHorario> estados);

    // Horarios libres sin candidatos que podrian servirle a un paciente recien inscrito.
    List<HorarioLiberado> findByEspecialidad_IdAndEstadoAndFechaHoraAfterOrderByFechaHoraAsc(
            Integer especialidadId, EstadoHorario estado, LocalDateTime desde);
}
