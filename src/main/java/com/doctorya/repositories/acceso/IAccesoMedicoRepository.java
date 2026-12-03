package com.doctorya.repositories.acceso;

import com.doctorya.entities.acceso.AccesoMedico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IAccesoMedicoRepository extends JpaRepository<AccesoMedico, Long> {

    // Administradores con acceso activo (sin mirar si el medico fue dado de baja).
    long countByRol_NombreAndActivoTrue(String nombreRol);

    // Administrador vigente: rol activo y medico que no fue dado de baja.
    @Query("""
            select count(a) > 0 from AccesoMedico a
            where a.medicoId = :medicoId and a.rol.nombre = :nombreRol and a.activo = true
              and exists (select 1 from Medico m where m.id = a.medicoId and m.activo = true)""")
    boolean esAdministradorVigente(@Param("medicoId") Long medicoId, @Param("nombreRol") String nombreRol);

    // El profesional tiene el permiso: acceso activo, rol que lo incluye y medico que no fue dado de baja.
    @Query("""
            select count(a) > 0 from AccesoMedico a join a.rol r join r.permisos p
            where a.medicoId = :medicoId and a.activo = true and p.codigo = :codigoPermiso
              and exists (select 1 from Medico m where m.id = a.medicoId and m.activo = true)""")
    boolean tienePermiso(@Param("medicoId") Long medicoId, @Param("codigoPermiso") String codigoPermiso);

    // Administradores vigentes distintos del indicado, para la regla del ultimo administrador.
    @Query("""
            select count(a) from AccesoMedico a
            where a.rol.nombre = :nombreRol and a.activo = true and a.medicoId <> :medicoId
              and exists (select 1 from Medico m where m.id = a.medicoId and m.activo = true)""")
    long contarAdministradoresVigentesExcepto(@Param("nombreRol") String nombreRol,
                                              @Param("medicoId") Long medicoId);
}
