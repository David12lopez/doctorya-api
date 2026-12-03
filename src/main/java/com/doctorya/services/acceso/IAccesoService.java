package com.doctorya.services.acceso;

import com.doctorya.dtos.acceso.AccesoResponse;
import com.doctorya.dtos.acceso.AuditoriaResponse;
import com.doctorya.dtos.acceso.PermisoResponse;
import com.doctorya.dtos.acceso.RolResponse;
import java.time.LocalDate;
import java.util.List;

public interface IAccesoService {

    String ROL_ADMINISTRADOR = "ADMINISTRADOR";

    List<RolResponse> listarRoles();

    List<PermisoResponse> listarPermisos();

    AccesoResponse consultarAcceso(Long medicoId);

    // Asigna o cambia el rol. Devuelve el mensaje de confirmacion.
    String cambiarRol(Long medicoId, Integer rolId, Long administradorId);

    // Activa o desactiva el acceso de un profesional que ya tiene rol.
    String cambiarAcceso(Long medicoId, boolean activo, Long administradorId);

    List<AuditoriaResponse> consultarAuditoria(Long medicoId, LocalDate desde, LocalDate hasta);
}
