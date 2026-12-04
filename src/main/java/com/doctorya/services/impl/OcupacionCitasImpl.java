package com.doctorya.services.impl;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.services.IOcupacionCitas;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Collectors;
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class OcupacionCitasImpl implements IOcupacionCitas {
    private final ICitaRepository citas;
    @Override
    public Set<LocalDateTime> iniciosOcupados(Long medicoId, LocalDateTime desde, LocalDateTime hasta) {
        return citas.findByMedico_IdAndSlotOcupadoAndFechaHoraInicioGreaterThanEqualAndFechaHoraInicioLessThan(
                medicoId,1,desde,hasta).stream().map(c -> c.getFechaHoraInicio()).collect(Collectors.toSet());
    }
    @Override
    public boolean hayCitasFuturasEnBloque(Long medicoId, int diaSemana, LocalTime horaInicio,
                                          LocalTime horaFin, LocalDateTime desde) {
        return citas.findByMedico_IdAndSlotOcupadoAndFechaHoraInicioGreaterThanEqual(medicoId,1,desde)
                .stream().anyMatch(c -> {
                    LocalDateTime inicio=c.getFechaHoraInicio();
                    LocalTime fin=inicio.plusMinutes(c.getDuracionMin()).toLocalTime();
                    return inicio.getDayOfWeek().getValue()==diaSemana
                            && inicio.toLocalTime().isBefore(horaFin) && fin.isAfter(horaInicio);
                });
    }
}
