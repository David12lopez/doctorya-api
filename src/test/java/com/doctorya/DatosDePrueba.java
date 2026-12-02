package com.doctorya;

import com.doctorya.entities.Especialidad;
import com.doctorya.entities.Medico;
import com.doctorya.entities.PaisTelefono;
import com.doctorya.entities.TipoDocumento;
import com.doctorya.repositories.IEspecialidadRepository;
import com.doctorya.repositories.IMedicoRepository;
import com.doctorya.repositories.IPaisTelefonoRepository;
import com.doctorya.repositories.ITipoDocumentoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// Datos base que comparten las pruebas de HU11 (la base H2 de pruebas arranca sin catalogos).
@Component
class DatosDePrueba {

    static final int MEDICINA_GENERAL = 1;
    static final int PEDIATRIA = 2;

    @Autowired private ITipoDocumentoRepository tipos;
    @Autowired private IPaisTelefonoRepository paises;
    @Autowired private IEspecialidadRepository especialidades;
    @Autowired private IMedicoRepository medicos;

    void catalogos() {
        TipoDocumento tipo = new TipoDocumento();
        tipo.setId(1);
        tipo.setNombre("Cédula de ciudadanía");
        tipo.setSigla("CC");
        tipos.save(tipo);
        PaisTelefono pais = new PaisTelefono();
        pais.setId(1);
        pais.setNombre("Colombia");
        pais.setIndicativoPais("+57");
        paises.save(pais);
        guardarEspecialidad(MEDICINA_GENERAL, "Medicina general");
        guardarEspecialidad(PEDIATRIA, "Pediatría");
    }

    private void guardarEspecialidad(int id, String nombre) {
        Especialidad e = new Especialidad();
        e.setId(id);
        e.setNombre(nombre);
        especialidades.save(e);
    }

    Long crearMedico(String nombre, String documento, String registro) {
        Medico m = new Medico();
        m.setNombres(nombre);
        m.setApellidos("Pérez");
        m.setTipoDocumento(tipos.findById(1).orElseThrow());
        m.setNumeroDocumento(documento);
        m.setCorreo(nombre.toLowerCase() + "@doctorya.com");
        m.setPaisTelefono(paises.findById(1).orElseThrow());
        m.setTelefono("3000000000");
        m.setRegistroMedico(registro);
        return medicos.save(m).getId();
    }
}
