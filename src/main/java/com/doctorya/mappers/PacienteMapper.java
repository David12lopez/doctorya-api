package com.doctorya.mappers;

import com.doctorya.dtos.PacienteParcialRequest;
import com.doctorya.dtos.PacienteRequest;
import com.doctorya.dtos.PacienteResponse;
import com.doctorya.dtos.TipoDocumentoResponse;
import com.doctorya.entities.Paciente;
import com.doctorya.entities.TipoDocumento;
import org.springframework.stereotype.Component;

@Component
public class PacienteMapper {

    public PacienteResponse aRespuesta(Paciente p) {
        TipoDocumento t = p.getTipoDocumento();
        return new PacienteResponse(p.getId(), p.getNombres(), p.getApellidos(),
                new TipoDocumentoResponse(t.getId(), t.getNombre(), t.getSigla()),
                p.getDocumento(), p.getFechaNacimiento(), p.getTelefono(), p.getEmail(), p.getDireccion(),
                p.isActivo(), p.getFechaBaja());
    }

    // Paciente nuevo: activo y sin fecha de baja, con el tipo de documento ya resuelto en el catalogo.
    public Paciente nuevo(PacienteRequest r, TipoDocumento tipo) {
        Paciente p = new Paciente();
        copiar(r, tipo, p);
        p.setActivo(true);
        p.setFechaBaja(null);
        return p;
    }

    // Reemplaza todos los datos editables (PUT).
    public void copiar(PacienteRequest r, TipoDocumento tipo, Paciente p) {
        p.setNombres(r.getNombres());
        p.setApellidos(r.getApellidos());
        p.setTipoDocumento(tipo);
        p.setDocumento(r.getDocumento());
        p.setFechaNacimiento(r.getFechaNacimiento());
        p.setTelefono(r.getTelefono());
        p.setEmail(r.getEmail());
        p.setDireccion(r.getDireccion());
    }

    // Aplica solo los campos presentes (PATCH). El tipo de documento, si llega, ya viene resuelto.
    public void aplicar(PacienteParcialRequest r, TipoDocumento tipo, Paciente p) {
        if (r.getNombres() != null) {
            p.setNombres(r.getNombres());
        }
        if (r.getApellidos() != null) {
            p.setApellidos(r.getApellidos());
        }
        if (tipo != null) {
            p.setTipoDocumento(tipo);
        }
        if (r.getDocumento() != null) {
            p.setDocumento(r.getDocumento());
        }
        if (r.getFechaNacimiento() != null) {
            p.setFechaNacimiento(r.getFechaNacimiento());
        }
        if (r.getTelefono() != null) {
            p.setTelefono(r.getTelefono());
        }
        if (r.getEmail() != null) {
            p.setEmail(r.getEmail());
        }
        if (r.getDireccion() != null) {
            p.setDireccion(r.getDireccion());
        }
    }
}
