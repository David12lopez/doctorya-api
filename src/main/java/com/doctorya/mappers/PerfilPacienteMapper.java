package com.doctorya.mappers;

import com.doctorya.dtos.PerfilPacienteResponse;
import com.doctorya.entities.Paciente;
import org.springframework.stereotype.Component;

// Convierte el paciente en la respuesta del perfil (HU08).
@Component
public class PerfilPacienteMapper {

    public PerfilPacienteResponse aRespuesta(Paciente p) {
        PerfilPacienteResponse r = new PerfilPacienteResponse();
        r.setId(p.getId());
        r.setNombres(p.getNombres());
        r.setApellidos(p.getApellidos());
        r.setTipoDocumento(p.getTipoDocumento() == null ? null : p.getTipoDocumento().getSigla());
        r.setDocumento(p.getDocumento());
        r.setFechaNacimiento(p.getFechaNacimiento());
        r.setEmail(p.getEmail());
        r.setTelefono(p.getTelefono());
        r.setDireccion(p.getDireccion());
        return r;
    }
}
