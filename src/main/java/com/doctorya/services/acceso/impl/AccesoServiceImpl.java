package com.doctorya.services.acceso.impl;

import com.doctorya.services.acceso.IAccesoService;
import com.doctorya.dtos.acceso.AccesoResponse;
import com.doctorya.dtos.acceso.AuditoriaResponse;
import com.doctorya.dtos.acceso.PermisoResponse;
import com.doctorya.dtos.acceso.RolResponse;
import com.doctorya.entities.acceso.AccesoMedico;
import com.doctorya.entities.acceso.AuditoriaPermisos;
import com.doctorya.entities.acceso.Permiso;
import com.doctorya.entities.acceso.Rol;
import com.doctorya.repositories.acceso.IAccesoMedicoRepository;
import com.doctorya.repositories.acceso.IAuditoriaPermisosRepository;
import com.doctorya.repositories.acceso.IPermisoRepository;
import com.doctorya.repositories.acceso.IRolRepository;
import com.doctorya.repositories.IMedicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// HU12: asignacion de roles, activacion de accesos e historial de cambios.
@Service
@RequiredArgsConstructor
public class AccesoServiceImpl implements IAccesoService {

    private final IRolRepository rolRepository;
    private final IPermisoRepository permisoRepository;
    private final IAccesoMedicoRepository accesoRepository;
    private final IAuditoriaPermisosRepository auditoriaRepository;
    private final IMedicoRepository medicoRepository;

    @Transactional(readOnly = true)
    @Override
    public List<RolResponse> listarRoles() {
        return rolRepository.findAll(Sort.by("id")).stream().map(this::convertirRol).toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<PermisoResponse> listarPermisos() {
        return permisoRepository.findAll(Sort.by("id")).stream()
                .map(p -> new PermisoResponse(p.getId(), p.getCodigo(), p.getDescripcion()))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public AccesoResponse consultarAcceso(Long medicoId) {
        verificarMedico(medicoId);
        return accesoRepository.findById(medicoId)
                .map(this::convertirAcceso)
                .orElse(new AccesoResponse(medicoId, null, false, List.of()));
    }

    // Asigna o cambia el rol. Devuelve el mensaje de confirmacion.
    @Transactional
    @Override
    public String cambiarRol(Long medicoId, Integer rolId, Long administradorId) {
        bloquearAdministradores();
        verificarMedico(medicoId);
        Rol nuevo = rolRepository.findById(rolId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Rol no encontrado"));
        Optional<AccesoMedico> existente = accesoRepository.findById(medicoId);

        // Cuando todavia no hay administradores, el primero se puede asignar sin identificar a nadie.
        boolean primerAdministrador = administradorId == null
                && esAdministrador(nuevo)
                && accesoRepository.contarAdministradoresVigentesExcepto(ROL_ADMINISTRADOR, medicoId) == 0;
        if (!primerAdministrador) {
            verificarAdministrador(administradorId);
        }

        String anterior = existente.map(a -> a.getRol().getNombre()).orElse(null);
        if (anterior != null && anterior.equals(nuevo.getNombre())) {
            return "Permisos actualizados";
        }

        if (existente.isPresent() && existente.get().isActivo()
                && esAdministrador(existente.get().getRol()) && !esAdministrador(nuevo)) {
            exigirOtroAdministradorActivo(medicoId);
        }

        AccesoMedico acceso = existente.orElseGet(() -> {
            AccesoMedico nuevoAcceso = new AccesoMedico();
            nuevoAcceso.setMedicoId(medicoId);
            nuevoAcceso.setActivo(true);
            return nuevoAcceso;
        });
        acceso.setRol(nuevo);
        accesoRepository.saveAndFlush(acceso);

        registrar(administradorId, medicoId, AuditoriaPermisos.TIPO_ROL, anterior, nuevo.getNombre());
        return "Permisos actualizados";
    }

    // Activa o desactiva el acceso de un profesional que ya tiene rol.
    @Transactional
    @Override
    public String cambiarAcceso(Long medicoId, boolean activo, Long administradorId) {
        bloquearAdministradores();
        verificarMedico(medicoId);
        verificarAdministrador(administradorId);
        AccesoMedico acceso = accesoRepository.findById(medicoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "El profesional no tiene un rol asignado"));

        String mensaje = activo ? "Acceso activado" : "Acceso desactivado";
        if (acceso.isActivo() == activo) {
            return mensaje;
        }
        if (!activo && esAdministrador(acceso.getRol())) {
            exigirOtroAdministradorActivo(medicoId);
        }

        acceso.setActivo(activo);
        accesoRepository.saveAndFlush(acceso);

        registrar(administradorId, medicoId, AuditoriaPermisos.TIPO_ACCESO,
                activo ? "INACTIVO" : "ACTIVO", activo ? "ACTIVO" : "INACTIVO");
        return mensaje;
    }

    @Transactional(readOnly = true)
    @Override
    public List<AuditoriaResponse> consultarAuditoria(Long medicoId, LocalDate desde, LocalDate hasta) {
        LocalDateTime inicio = desde == null ? null : desde.atStartOfDay();
        LocalDateTime fin = hasta == null ? null : hasta.plusDays(1).atStartOfDay();
        return auditoriaRepository.buscar(medicoId, inicio, fin).stream()
                .map(a -> new AuditoriaResponse(a.getId(), a.getFecha(), a.getAdministradorId(),
                        a.getMedicoId(), a.getTipoCambio(), a.getValorAnterior(), a.getValorNuevo()))
                .toList();
    }

    private void verificarMedico(Long medicoId) {
        if (medicoId == null || medicoId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datos inválidos");
        }
        if (!medicoRepository.existsById(medicoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado");
        }
    }

    // Provisional: mientras no haya login, el administrador llega en el encabezado X-Administrador-Id.
    private void verificarAdministrador(Long administradorId) {
        if (administradorId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Se requiere el identificador del administrador");
        }
        // Debe ser administrador con acceso activo y no estar dado de baja como medico.
        if (!accesoRepository.esAdministradorVigente(administradorId, ROL_ADMINISTRADOR)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo un administrador activo puede gestionar permisos");
        }
    }

    // Debe ser lo primero que hace una operacion que cambia roles o accesos: ver IRolRepository.bloquearPorNombre.
    private void bloquearAdministradores() {
        rolRepository.bloquearPorNombre(ROL_ADMINISTRADOR);
    }

    // El cambio en curso deja de contar a este administrador; debe quedar al menos otro vigente.
    private void exigirOtroAdministradorActivo(Long medicoId) {
        if (accesoRepository.contarAdministradoresVigentesExcepto(ROL_ADMINISTRADOR, medicoId) < 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Debe existir al menos un administrador activo");
        }
    }

    private boolean esAdministrador(Rol rol) {
        return ROL_ADMINISTRADOR.equals(rol.getNombre());
    }

    private void registrar(Long administradorId, Long medicoId, String tipo, String anterior, String nuevo) {
        AuditoriaPermisos registro = new AuditoriaPermisos();
        registro.setFecha(LocalDateTime.now());
        registro.setAdministradorId(administradorId);
        registro.setMedicoId(medicoId);
        registro.setTipoCambio(tipo);
        registro.setValorAnterior(anterior);
        registro.setValorNuevo(nuevo);
        auditoriaRepository.save(registro);
    }

    private RolResponse convertirRol(Rol rol) {
        return new RolResponse(rol.getId(), rol.getNombre(), rol.getDescripcion(), codigos(rol));
    }

    private AccesoResponse convertirAcceso(AccesoMedico acceso) {
        List<String> permisos = acceso.isActivo() ? codigos(acceso.getRol()) : List.of();
        return new AccesoResponse(acceso.getMedicoId(), acceso.getRol().getNombre(), acceso.isActivo(), permisos);
    }

    private List<String> codigos(Rol rol) {
        return rol.getPermisos().stream().map(Permiso::getCodigo).sorted().toList();
    }
}
