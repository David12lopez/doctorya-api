package com.doctorya.repositories;
import com.doctorya.entities.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
public interface ICitaRepository extends JpaRepository<Cita,Long> {
    boolean existsByMedico_IdAndEstado_Nombre(Long medicoId, String estado);
    boolean existsByMedico_IdAndFechaHoraInicioAndSlotOcupado(Long medicoId, LocalDateTime inicio, Integer slotOcupado);
    List<Cita> findByMedico_IdAndSlotOcupadoAndFechaHoraInicioGreaterThanEqualAndFechaHoraInicioLessThan(
            Long medicoId, Integer slotOcupado, LocalDateTime desde, LocalDateTime hasta);
    List<Cita> findByMedico_IdAndSlotOcupadoAndFechaHoraInicioGreaterThanEqual(
            Long medicoId, Integer slotOcupado, LocalDateTime desde);
}
