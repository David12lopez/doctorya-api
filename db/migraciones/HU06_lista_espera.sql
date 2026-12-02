-- HU06 - Listas de espera de citas medicas.
-- Este bloque tambien esta en db/init.sql. Este archivo es para quienes ya tienen
-- el contenedor de MySQL creado (init.sql no se vuelve a ejecutar en ese caso).
-- Requiere que ya existan las tablas medicos y pacientes (HU07).
SET NAMES utf8mb4;

-- Catalogo de especialidades medicas.
CREATE TABLE especialidades (
    id INT NOT NULL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    CONSTRAINT uk_especialidad_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Solicitudes de pacientes que esperan un espacio. El medico es opcional:
-- si viene vacio, el paciente acepta cualquier medico de la especialidad.
CREATE TABLE lista_espera (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    paciente_id INT NOT NULL,
    especialidad_id INT NOT NULL,
    medico_id BIGINT NULL,
    fecha_inscripcion DATETIME(6) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    fecha_retiro DATETIME(6) NULL,
    CONSTRAINT fk_lista_espera_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes(id),
    CONSTRAINT fk_lista_espera_especialidad FOREIGN KEY (especialidad_id) REFERENCES especialidades(id),
    CONSTRAINT fk_lista_espera_medico FOREIGN KEY (medico_id) REFERENCES medicos(id),
    INDEX ix_lista_espera_orden (especialidad_id, estado, fecha_inscripcion, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Horarios que se liberaron (por ejemplo, por una cita cancelada).
CREATE TABLE horarios_liberados (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    medico_id BIGINT NOT NULL,
    especialidad_id INT NOT NULL,
    fecha_hora DATETIME NOT NULL,
    estado VARCHAR(20) NOT NULL,
    fecha_registro DATETIME(6) NOT NULL,
    CONSTRAINT fk_horario_liberado_medico FOREIGN KEY (medico_id) REFERENCES medicos(id),
    CONSTRAINT fk_horario_liberado_especialidad FOREIGN KEY (especialidad_id) REFERENCES especialidades(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Cada vez que un horario se ofrece a un paciente de la lista queda un registro.
CREATE TABLE ofertas_lista_espera (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    horario_id BIGINT NOT NULL,
    solicitud_id BIGINT NOT NULL,
    fecha_envio DATETIME(6) NOT NULL,
    fecha_limite DATETIME(6) NOT NULL,
    fecha_respuesta DATETIME(6) NULL,
    estado VARCHAR(20) NOT NULL,
    canal_notificacion VARCHAR(20) NOT NULL,
    CONSTRAINT uk_oferta_horario_solicitud UNIQUE (horario_id, solicitud_id),
    CONSTRAINT fk_oferta_horario FOREIGN KEY (horario_id) REFERENCES horarios_liberados(id),
    CONSTRAINT fk_oferta_solicitud FOREIGN KEY (solicitud_id) REFERENCES lista_espera(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO especialidades (id, nombre) VALUES
    (1, 'Medicina general'),
    (2, 'Pediatría'),
    (3, 'Ginecología'),
    (4, 'Cardiología'),
    (5, 'Dermatología'),
    (6, 'Psicología');
