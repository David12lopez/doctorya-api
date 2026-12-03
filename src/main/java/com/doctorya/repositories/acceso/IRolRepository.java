package com.doctorya.repositories.acceso;

import com.doctorya.entities.acceso.Rol;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IRolRepository extends JpaRepository<Rol, Integer> {

    // Bloquea la fila del rol hasta el fin de la transaccion. Se usa como candado unico para serializar
    // los cambios de roles y accesos, y asi no dejar la plataforma sin administrador activo.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rol r where r.nombre = :nombre")
    Optional<Rol> bloquearPorNombre(@Param("nombre") String nombre);
}
