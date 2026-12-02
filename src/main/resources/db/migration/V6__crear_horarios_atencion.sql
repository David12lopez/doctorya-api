-- V6: horarios de atención de cada médico (HU11).
-- Es la plantilla semanal: cada fila es un bloque de un día de la semana (1 lunes a 7 domingo).
-- Los espacios disponibles no se guardan: se calculan a partir de estos bloques y de las citas ocupadas.

CREATE TABLE horarios_atencion (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    medico_id BIGINT NOT NULL,
    dia_semana INT NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    duracion_cita_min INT NOT NULL DEFAULT 30,
    CONSTRAINT fk_horario_atencion_medico FOREIGN KEY (medico_id)
        REFERENCES medicos(id) ON DELETE CASCADE,
    CONSTRAINT ck_horario_atencion_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_horario_atencion_horas CHECK (hora_fin > hora_inicio),
    CONSTRAINT ck_horario_atencion_duracion CHECK (duracion_cita_min > 0),
    INDEX ix_horario_atencion_medico_dia (medico_id, dia_semana)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
