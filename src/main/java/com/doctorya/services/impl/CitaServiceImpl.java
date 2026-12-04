package com.doctorya.services.impl;
import com.doctorya.dtos.CitaResponse;
import com.doctorya.dtos.CrearCitaRequest;
import com.doctorya.dtos.CrearCitaResponse;
import com.doctorya.entities.Cita;
import com.doctorya.entities.TipoEstadoCita;
import com.doctorya.repositories.ICitaRepository;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IEstadoCitaRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPacienteRepository;
import com.doctorya.services.ICitaService;
import com.doctorya.services.IDisponibilidadService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.doctorya.exception.ConflictoException;
import com.doctorya.exception.RecursoNoEncontradoException;
import com.doctorya.exception.SolicitudInvalidaException;
import java.time.Clock;
import java.time.LocalDateTime;
@Service @RequiredArgsConstructor
public class CitaServiceImpl implements ICitaService {
    // Valor de slot_ocupado de una cita activa; la restriccion uk_cita_slot solo cuenta estos valores.
    private static final int SLOT_OCUPADO=1;
    private final ICitaRepository citas;
    private final IPacienteRepository pacientes;
    private final IMedicoRepository medicos;
    private final IEspecialidadRepository especialidades;
    private final IEstadoCitaRepository estados;
    private final IDisponibilidadService disponibilidad;
    private final Validator validator;
    private final Clock reloj;
    private final org.springframework.context.ApplicationEventPublisher eventos;

    @Override @Transactional
    public CrearCitaResponse crearCita(CrearCitaRequest request) {
        if(request != null && (request.getFechaHoraInicio() == null || request.getFechaHoraInicio().getYear() > 9999 || !request.getFechaHoraInicio().isAfter(LocalDateTime.now(reloj))))
            throw new SolicitudInvalidaException("Fecha inválida");
        if(request==null || !validator.validate(request).isEmpty())
            throw new SolicitudInvalidaException("Datos inválidos");
        var paciente=pacientes.findByIdAndActivoTrue(request.getPacienteId()).orElseThrow(() ->
                new RecursoNoEncontradoException("Paciente no encontrado"));
        var medico=medicos.bloquearPorId(request.getMedicoId()).orElseThrow(() ->
                new RecursoNoEncontradoException("Médico no encontrado"));
        if (!medico.isActivo())
            throw new ConflictoException("No es posible agendar una cita con un médico inactivo");
        var especialidad=especialidades.findById(request.getEspecialidadId()).orElseThrow(() ->
                new RecursoNoEncontradoException("Especialidad no encontrada"));
        // HU11 comprueba especialidad, bloque semanal y duración del espacio.
        if(!disponibilidad.esHorarioHabilitado(medico.getId(),especialidad.getId(),request.getFechaHoraInicio()))
            throw new SolicitudInvalidaException("Horario no disponible, seleccione otro");
        int duracion=disponibilidad.duracionDelEspacio(medico.getId(),request.getFechaHoraInicio())
                .orElseThrow(() -> new SolicitudInvalidaException("Horario no disponible, seleccione otro"));
        if(horarioOcupado(medico.getId(),request.getFechaHoraInicio()))
            throw ocupado();
        Cita cita=new Cita();
        cita.setPaciente(paciente); cita.setMedico(medico); cita.setEspecialidad(especialidad);
        cita.setFechaHoraInicio(request.getFechaHoraInicio()); cita.setDuracionMin(duracion);
        cita.setEstado(estados.findById(TipoEstadoCita.AGENDADA.getId()).orElseThrow(() ->
                new IllegalStateException("Falta el estado AGENDADA en el catálogo de citas")));
        cita.setSlotOcupado(SLOT_OCUPADO);
        try {
            // La restricción también protege frente a dos solicitudes simultáneas.
            citas.saveAndFlush(cita);
        } catch(DataIntegrityViolationException e) {
            for(Throwable causa=e; causa!=null; causa=causa.getCause())
                if(causa.getMessage()!=null && causa.getMessage().toLowerCase(java.util.Locale.ROOT).contains("uk_cita_slot"))
                    throw ocupado();
            throw e;
        }
        eventos.publishEvent(new com.doctorya.services.CitaAgendada(
                cita.getCitaId(), paciente.getNombres() + " " + paciente.getApellidos(), paciente.getEmail(),
                paciente.getTelefono(), medico.getNombres() + " " + medico.getApellidos(),
                especialidad.getNombre(), cita.getFechaHoraInicio(), duracion));
        return new CrearCitaResponse("Cita agendada",cita.getCitaId());
    }

    @Override @Transactional(readOnly=true)
    public boolean horarioOcupado(Long medicoId, java.time.LocalDateTime inicio) {
        return citas.existsByMedico_IdAndFechaHoraInicioAndSlotOcupado(medicoId,inicio,SLOT_OCUPADO);
    }

    @Override @Transactional(readOnly=true)
    public CitaResponse consultar(Long citaId) {
        if(citaId==null || citaId<=0)
            throw new SolicitudInvalidaException("ID de cita inválido");
        Cita c=citas.findById(citaId).orElseThrow(() ->
                new RecursoNoEncontradoException("Cita no encontrada"));
        return new CitaResponse(c.getCitaId(),c.getPaciente().getId(),
                c.getPaciente().getNombres() + " " + c.getPaciente().getApellidos(),
                c.getMedico().getId(), c.getMedico().getNombres() + " " + c.getMedico().getApellidos(),
                c.getEspecialidad().getId(), c.getEspecialidad().getNombre(), c.getFechaHoraInicio(),
                c.getFechaHoraInicio().plusMinutes(c.getDuracionMin()),c.getDuracionMin(),
                c.getEstado().getId(),c.getEstado().getNombre());
    }

    private ConflictoException ocupado() {
        return new ConflictoException("Horario no disponible, seleccione otro");
    }
}
