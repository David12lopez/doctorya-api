-- V2: perfil de paciente (HU07) y nuevos tipos de documento.

INSERT INTO tipos_documento (id, nombre, sigla) VALUES
    (4, 'Tarjeta de identidad', 'TI'),
    (5, 'Registro civil', 'RC');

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
