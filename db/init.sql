-- MySQL ejecuta este archivo solo al inicializar un volumen vacio.
SET NAMES utf8mb4;

CREATE TABLE tipos_documento (
    id INT NOT NULL PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL,
    sigla VARCHAR(2) NOT NULL,
    CONSTRAINT uk_tipo_documento_sigla UNIQUE (sigla)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE paises_telefono (
    id INT NOT NULL PRIMARY KEY,
    indicativo_pais VARCHAR(5) NOT NULL,
    nombre VARCHAR(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE medicos (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    apellidos VARCHAR(100) NOT NULL,
    correo VARCHAR(254) NOT NULL,
    formacion VARCHAR(150),
    nombres VARCHAR(100) NOT NULL,
    numero_documento VARCHAR(20) NOT NULL,
    registro_medico VARCHAR(30) NOT NULL,
    telefono VARCHAR(10) NOT NULL,
    pais_telefono_id INT NOT NULL,
    tipo_documento_id INT NOT NULL,
    CONSTRAINT uk_medico_documento UNIQUE (tipo_documento_id, numero_documento),
    CONSTRAINT uk_medico_registro UNIQUE (registro_medico),
    CONSTRAINT fk_medico_pais FOREIGN KEY (pais_telefono_id) REFERENCES paises_telefono(id),
    CONSTRAINT fk_medico_tipo_documento FOREIGN KEY (tipo_documento_id) REFERENCES tipos_documento(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE pacientes (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    tipo_documento_id INT NOT NULL,
    documento VARCHAR(20) NOT NULL,
    fecha_nacimiento DATE NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    email VARCHAR(100) NOT NULL,
    direccion VARCHAR(150),
    CONSTRAINT uk_paciente_documento UNIQUE (tipo_documento_id, documento),
    CONSTRAINT uk_paciente_email UNIQUE (email),
    CONSTRAINT fk_paciente_tipo_documento FOREIGN KEY (tipo_documento_id) REFERENCES tipos_documento(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO tipos_documento (id, nombre, sigla) VALUES
    (1, 'Cédula de ciudadanía', 'CC'),
    (2, 'Cédula de extranjería', 'CE'),
    (3, 'Pasaporte', 'PP'),
    (4, 'Tarjeta de identidad', 'TI'),
    (5, 'Registro civil', 'RC');

INSERT INTO paises_telefono (id, indicativo_pais, nombre)
VALUES (1, '+57', 'Colombia');

-- HU06 - Listas de espera de citas medicas.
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
