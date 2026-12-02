-- V5: especialidades de cada médico (HU11). Un médico puede tener una o varias.

CREATE TABLE medico_especialidad (
    medico_id BIGINT NOT NULL,
    especialidad_id INT NOT NULL,
    PRIMARY KEY (medico_id, especialidad_id),
    CONSTRAINT fk_medico_especialidad_medico FOREIGN KEY (medico_id)
        REFERENCES medicos(id) ON DELETE CASCADE,
    CONSTRAINT fk_medico_especialidad_especialidad FOREIGN KEY (especialidad_id)
        REFERENCES especialidades(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
