-- HU12 - Gestion de permisos y accesos del personal medico.
-- Este archivo es independiente de db/init.sql: se ejecuta a mano una sola vez en cada base.
-- Requiere que ya exista la tabla medicos (HU10).
SET NAMES utf8mb4;

CREATE TABLE roles (
    id INT NOT NULL PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL,
    descripcion VARCHAR(200),
    CONSTRAINT uk_rol_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Catalogo cerrado: cada codigo debe ser comprobado por el codigo que protege la funcionalidad.
CREATE TABLE permisos (
    id INT NOT NULL PRIMARY KEY,
    codigo VARCHAR(60) NOT NULL,
    descripcion VARCHAR(200),
    CONSTRAINT uk_permiso_codigo UNIQUE (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rol_permisos (
    rol_id INT NOT NULL,
    permiso_id INT NOT NULL,
    PRIMARY KEY (rol_id, permiso_id),
    CONSTRAINT fk_rol_permisos_rol FOREIGN KEY (rol_id) REFERENCES roles(id),
    CONSTRAINT fk_rol_permisos_permiso FOREIGN KEY (permiso_id) REFERENCES permisos(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Rol y estado de acceso de cada profesional. Se borra junto con el medico para no
-- impedir su eliminacion (HU10).
CREATE TABLE acceso_medico (
    medico_id BIGINT NOT NULL PRIMARY KEY,
    rol_id INT NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_acceso_medico FOREIGN KEY (medico_id) REFERENCES medicos(id) ON DELETE CASCADE,
    CONSTRAINT fk_acceso_rol FOREIGN KEY (rol_id) REFERENCES roles(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Historial de cambios. Sin llaves foraneas para conservarlo aunque el medico se elimine.
-- administrador_id es NULL solo cuando se asigna el primer administrador.
CREATE TABLE auditoria_permisos (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    fecha DATETIME(6) NOT NULL,
    administrador_id BIGINT NULL,
    medico_id BIGINT NOT NULL,
    tipo_cambio VARCHAR(20) NOT NULL,
    valor_anterior VARCHAR(100),
    valor_nuevo VARCHAR(100),
    INDEX ix_auditoria_medico (medico_id, fecha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO roles (id, nombre, descripcion) VALUES
    (1, 'ADMINISTRADOR', 'Gestiona la plataforma, los perfiles y los permisos'),
    (2, 'MEDICO', 'Atiende pacientes y accede a su informacion medica'),
    (3, 'RECEPCION', 'Personal administrativo; no accede a informacion medica');

INSERT INTO permisos (id, codigo, descripcion) VALUES
    (1, 'MEDICO_ADMINISTRAR', 'Crear, editar y borrar perfiles de medicos'),
    (2, 'MEDICO_VER', 'Ver perfiles de medicos'),
    (3, 'ESPECIALIDAD_ASIGNAR', 'Asignar especialidades y horarios'),
    (4, 'PACIENTE_ESCRIBIR', 'Crear y editar perfiles de pacientes'),
    (5, 'PACIENTE_VER', 'Ver datos de contacto del paciente'),
    (6, 'CITA_AGENDAR', 'Agendar o cancelar citas'),
    (7, 'AGENDA_VER', 'Consultar calendario y agenda'),
    (8, 'ASISTENCIA_REGISTRAR', 'Registrar asistencia a citas'),
    (9, 'LISTA_ESPERA_GESTIONAR', 'Gestionar la lista de espera'),
    (10, 'INFO_MEDICA_VER', 'Ver informacion medica del paciente'),
    (11, 'INFO_MEDICA_ESCRIBIR', 'Registrar o editar informacion medica'),
    (12, 'PERMISO_GESTIONAR', 'Gestionar permisos y activar o desactivar accesos'),
    (13, 'AUDITORIA_VER', 'Ver el historial de cambios de permisos');

-- ADMINISTRADOR: todo salvo informacion medica.
INSERT INTO rol_permisos (rol_id, permiso_id) VALUES
    (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 12), (1, 13);
-- MEDICO.
INSERT INTO rol_permisos (rol_id, permiso_id) VALUES
    (2, 2), (2, 5), (2, 7), (2, 8), (2, 10), (2, 11);
-- RECEPCION.
INSERT INTO rol_permisos (rol_id, permiso_id) VALUES
    (3, 2), (3, 4), (3, 5), (3, 6), (3, 7), (3, 8), (3, 9);
