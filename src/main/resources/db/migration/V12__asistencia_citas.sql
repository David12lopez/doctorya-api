-- HU05: registro de asistencia de pacientes a citas medicas.
-- Estados nuevos de la cita: la cita pasa a ASISTIDA o NO_ASISTIO cuando se registra la asistencia.
INSERT INTO estados_cita (id,nombre) VALUES (3,'ASISTIDA'),(4,'NO_ASISTIO');

-- Una fila por cita. El UNIQUE sobre cita_id impide registrar dos veces la asistencia de la misma cita.
CREATE TABLE asistencias (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cita_id BIGINT NOT NULL,
    resultado VARCHAR(15) NOT NULL,
    registrado_por BIGINT NOT NULL,
    fecha_registro DATETIME(6) NOT NULL,
    observacion VARCHAR(255) NULL,
    CONSTRAINT uk_asistencia_cita UNIQUE (cita_id),
    CONSTRAINT fk_asistencia_cita FOREIGN KEY (cita_id) REFERENCES citas(id_cita),
    CONSTRAINT fk_asistencia_medico FOREIGN KEY (registrado_por) REFERENCES medicos(id),
    CONSTRAINT ck_asistencia_resultado CHECK (resultado IN ('ASISTIO','NO_ASISTIO')),
    INDEX ix_asistencia_registrado_por (registrado_por)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
