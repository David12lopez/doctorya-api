package com.doctorya.mappers;

import com.doctorya.dtos.OfertaResponse;
import com.doctorya.dtos.SolicitudListaEsperaResponse;
import com.doctorya.entities.HorarioLiberado;
import com.doctorya.entities.Medico;
import com.doctorya.entities.OfertaListaEspera;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.SolicitudListaEspera;
import org.springframework.stereotype.Component;

// Convierte las entidades de la lista de espera (HU06) en las respuestas del API.
@Component
public class ListaEsperaMapper {

    public SolicitudListaEsperaResponse aRespuesta(SolicitudListaEspera s, Integer posicion) {
        SolicitudListaEsperaResponse r = new SolicitudListaEsperaResponse();
        r.setId(s.getId());
        r.setPacienteId(s.getPaciente().getId());
        r.setPaciente(s.getPaciente().getNombres() + " " + s.getPaciente().getApellidos());
        r.setDocumentoPaciente(s.getPaciente().getDocumento());
        r.setEspecialidadId(s.getEspecialidad().getId());
        r.setEspecialidad(s.getEspecialidad().getNombre());
        r.setMedicoId(idMedico(s.getMedico()));
        r.setMedico(s.getMedico() == null ? "Cualquier médico"
                : s.getMedico().getNombres() + " " + s.getMedico().getApellidos());
        r.setFechaInscripcion(s.getFechaInscripcion());
        r.setEstado(s.getEstado().name());
        r.setPosicion(posicion);
        r.setFechaRetiro(s.getFechaRetiro());
        return r;
    }

    public OfertaResponse aRespuesta(OfertaListaEspera o) {
        OfertaResponse r = new OfertaResponse();
        HorarioLiberado h = o.getHorario();
        Paciente p = o.getSolicitud().getPaciente();
        r.setId(o.getId());
        r.setHorarioId(h.getId());
        r.setSolicitudId(o.getSolicitud().getId());
        r.setPaciente(p.getNombres() + " " + p.getApellidos());
        r.setEspecialidad(h.getEspecialidad().getNombre());
        r.setMedico(h.getMedico().getNombres() + " " + h.getMedico().getApellidos());
        r.setFechaHoraCita(h.getFechaHora());
        r.setFechaLimiteRespuesta(o.getFechaLimite());
        r.setEstado(o.getEstado().name());
        r.setCanalNotificacion(o.getCanalNotificacion());
        return r;
    }

    private Long idMedico(Medico medico) {
        return medico == null ? null : medico.getId();
    }
}
