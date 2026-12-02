package com.doctorya.repositories;

import com.doctorya.entities.HorarioAtencion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IHorarioAtencionRepository extends JpaRepository<HorarioAtencion, Long> {

    List<HorarioAtencion> findByMedico_IdOrderByDiaSemanaAscHoraInicioAsc(Long medicoId);

    List<HorarioAtencion> findByMedico_IdAndDiaSemana(Long medicoId, Integer diaSemana);

    Optional<HorarioAtencion> findByIdAndMedico_Id(Long id, Long medicoId);
}
