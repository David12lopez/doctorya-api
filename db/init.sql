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
