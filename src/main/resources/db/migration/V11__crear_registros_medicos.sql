-- V11: informacion medica de los pacientes (HU09).
-- Es un historial de solo agregar: actualizar un registro crea una version nueva y la anterior
-- queda guardada (vigente = FALSE) con su fecha y su medico responsable.

CREATE TABLE registros_medicos (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    paciente_id INT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    descripcion VARCHAR(1000) NOT NULL,
    version_registro INT NOT NULL,
    vigente BOOLEAN NOT NULL,
    registro_origen_id BIGINT NULL,
    fecha_registro DATETIME(6) NOT NULL,
    medico_id BIGINT NOT NULL,
    CONSTRAINT fk_registro_medico_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes(id),
    CONSTRAINT fk_registro_medico_medico FOREIGN KEY (medico_id) REFERENCES medicos(id),
    CONSTRAINT ck_registro_medico_version CHECK (version_registro > 0),
    INDEX ix_registro_medico_paciente (paciente_id, vigente),
    INDEX ix_registro_medico_origen (registro_origen_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
