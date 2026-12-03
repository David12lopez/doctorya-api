package com.doctorya.services.impl;

import com.doctorya.dtos.DisponibilidadResponse;
import com.doctorya.dtos.EspacioDisponibleResponse;
import com.doctorya.entities.Especialidad;
import com.doctorya.entities.HorarioAtencion;
import com.doctorya.entities.Medico;
import com.doctorya.entities.MedicoEspecialidad;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IHorarioAtencionRepository;
import com.doctorya.repositories.IMedicoEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.services.IDisponibilidadService;
import com.doctorya.services.IOcupacionCitas;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Los espacios no se guardan: se calculan expandiendo los bloques semanales de cada medico
// y quitando los que ya estan ocupados por una cita activa.
@Service
@RequiredArgsConstructor
public class DisponibilidadServiceImpl implements IDisponibilidadService {

    private static final int MAXIMO_DIAS = 31;
    private static final String SIN_ESPACIOS = "No hay horarios disponibles para los criterios seleccionados";

    private final IMedicoRepository medicoRepository;
    private final IEspecialidadRepository especialidadRepository;
    private final IMedicoEspecialidadRepository medicoEspecialidadRepository;
    private final IHorarioAtencionRepository horarioRepository;
    private final IOcupacionCitas ocupacionCitas;
    private final Clock reloj;

    @Transactional(readOnly = true)
    @Override
    public DisponibilidadResponse consultar(Integer especialidadId, Long medicoId, LocalDate desde, LocalDate hasta) {
        validarParametros(especialidadId, medicoId, desde, hasta);
        Especialidad especialidad = especialidadId == null ? null : especialidadRepository.findById(especialidadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Especialidad no encontrada"));

        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<EspacioDisponibleResponse> espacios = new ArrayList<>();
        for (Medico medico : medicosAConsultar(especialidad, medicoId)) {
            espacios.addAll(espaciosDe(medico, especialidad, desde, hasta, ahora));
        }
        espacios.sort(Comparator.comparing(EspacioDisponibleResponse::getInicio)
                .thenComparing(EspacioDisponibleResponse::getMedicoId));
        return new DisponibilidadResponse(espacios.isEmpty() ? SIN_ESPACIOS : null, espacios);
    }

    @Transactional(readOnly = true)
    @Override
    public boolean esHorarioHabilitado(Long medicoId, Integer especialidadId, LocalDateTime inicio) {
        return medicoRepository.existsByIdAndActivoTrue(medicoId)
                && medicoEspecialidadRepository.existsByMedico_IdAndEspecialidad_Id(medicoId, especialidadId)
                && duracionDelEspacio(medicoId, inicio).isPresent();
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<Integer> duracionDelEspacio(Long medicoId, LocalDateTime inicio) {
        if (!medicoRepository.existsByIdAndActivoTrue(medicoId)) {
            return Optional.empty();
        }
        return horarioRepository.findByMedico_IdAndDiaSemana(medicoId, inicio.getDayOfWeek().getValue()).stream()
                .filter(bloque -> encaja(bloque, inicio.toLocalTime()))
                .map(HorarioAtencion::getDuracionCitaMin)
                .findFirst();
    }

    // La hora debe estar dentro del bloque, alinearse con la grilla de la duracion y terminar antes del fin.
    private boolean encaja(HorarioAtencion bloque, LocalTime hora) {
        int inicio = bloque.getHoraInicio().toSecondOfDay();
        int fin = bloque.getHoraFin().toSecondOfDay();
        int duracion = bloque.getDuracionCitaMin() * 60;
        int actual = hora.toSecondOfDay();
        return hora.getNano() == 0 && actual >= inicio && actual + duracion <= fin
                && (actual - inicio) % duracion == 0;
    }

    private void validarParametros(Integer especialidadId, Long medicoId, LocalDate desde, LocalDate hasta) {
        if (especialidadId == null && medicoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indique la especialidad o el médico");
        }
        if (desde == null || hasta == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las fechas desde y hasta son obligatorias");
        }
        if (hasta.isBefore(desde)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha hasta no puede ser anterior a la fecha desde");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAXIMO_DIAS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El rango de fechas no puede superar " + MAXIMO_DIAS + " días");
        }
    }

    private List<Medico> medicosAConsultar(Especialidad especialidad, Long medicoId) {
        if (medicoId != null) {
            Medico medico = medicoRepository.findById(medicoId).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado"));
            if (!medico.isActivo()) {
                return List.of();
            }
            boolean noTieneLaEspecialidad = especialidad != null
                    && !medicoEspecialidadRepository.existsByMedico_IdAndEspecialidad_Id(medicoId, especialidad.getId());
            return noTieneLaEspecialidad ? List.of() : List.of(medico);
        }
        return medicoEspecialidadRepository.findByEspecialidad_IdOrderByMedico_IdAsc(especialidad.getId()).stream()
                .map(MedicoEspecialidad::getMedico).filter(Medico::isActivo).toList();
    }

    private List<EspacioDisponibleResponse> espaciosDe(Medico medico, Especialidad especialidad,
                                                       LocalDate desde, LocalDate hasta, LocalDateTime ahora) {
        List<HorarioAtencion> bloques = horarioRepository.findByMedico_IdOrderByDiaSemanaAscHoraInicioAsc(medico.getId());
        if (bloques.isEmpty()) {
            return List.of();
        }
        Set<LocalDateTime> ocupados = ocupacionCitas.iniciosOcupados(
                medico.getId(), desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
        String nombreMedico = medico.getNombres() + " " + medico.getApellidos();

        List<EspacioDisponibleResponse> espacios = new ArrayList<>();
        for (LocalDate fecha = desde; !fecha.isAfter(hasta); fecha = fecha.plusDays(1)) {
            int dia = fecha.getDayOfWeek().getValue();
            for (HorarioAtencion bloque : bloques) {
                if (bloque.getDiaSemana() != dia) {
                    continue;
                }
                LocalTime hora = bloque.getHoraInicio();
                while (!hora.plusMinutes(bloque.getDuracionCitaMin()).isAfter(bloque.getHoraFin())
                        && hora.plusMinutes(bloque.getDuracionCitaMin()).isAfter(hora)) {
                    LocalDateTime inicio = fecha.atTime(hora);
                    if (inicio.isAfter(ahora) && !ocupados.contains(inicio)) {
                        espacios.add(new EspacioDisponibleResponse(medico.getId(), nombreMedico,
                                especialidad == null ? null : especialidad.getId(),
                                especialidad == null ? null : especialidad.getNombre(),
                                inicio, inicio.plusMinutes(bloque.getDuracionCitaMin())));
                    }
                    hora = hora.plusMinutes(bloque.getDuracionCitaMin());
                }
            }
        }
        return espacios;
    }
}
