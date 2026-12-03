package com.doctorya.mappers;

import com.doctorya.dtos.RegistroMedicoResponse;
import com.doctorya.entities.RegistroMedico;
import org.springframework.stereotype.Component;

@Component
public class RegistroMedicoMapper {

    public RegistroMedicoResponse aRespuesta(RegistroMedico r) {
        return new RegistroMedicoResponse(r.getId(), r.getPaciente().getId(), r.getTipo().name(),
                r.getDescripcion(), r.getVersion(), r.isVigente(), r.getFechaRegistro(),
                r.getMedico().getId(), r.getMedico().getNombres() + " " + r.getMedico().getApellidos());
    }
}
