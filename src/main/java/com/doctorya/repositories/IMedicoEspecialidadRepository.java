package com.doctorya.repositories;

import com.doctorya.entities.MedicoEspecialidad;
import com.doctorya.entities.MedicoEspecialidadId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IMedicoEspecialidadRepository extends JpaRepository<MedicoEspecialidad, MedicoEspecialidadId> {

    List<MedicoEspecialidad> findByMedico_IdOrderByEspecialidad_IdAsc(Long medicoId);

    List<MedicoEspecialidad> findByEspecialidad_IdOrderByMedico_IdAsc(Integer especialidadId);

    boolean existsByMedico_IdAndEspecialidad_Id(Long medicoId, Integer especialidadId);
}
