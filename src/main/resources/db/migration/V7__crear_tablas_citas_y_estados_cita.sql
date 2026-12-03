-- Estado inicial del agendamiento (HU01).
CREATE TABLE estados_cita (
 id INT NOT NULL PRIMARY KEY,
 nombre VARCHAR(30) NOT NULL,
 CONSTRAINT uk_estado_cita_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO estados_cita (id,nombre) VALUES (1,'AGENDADA');

CREATE TABLE citas (
 id_cita BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 paciente_id INT NOT NULL,
 medico_id BIGINT NOT NULL,
 especialidad_id INT NOT NULL,
 fecha_hora_inicio DATETIME(6) NOT NULL,
 duracion_min INT NOT NULL,
 estado_id INT NOT NULL,
 slot_ocupado INT NULL,
 CONSTRAINT fk_cita_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes(id),
 CONSTRAINT fk_cita_medico FOREIGN KEY (medico_id) REFERENCES medicos(id),
 CONSTRAINT fk_cita_especialidad FOREIGN KEY (especialidad_id) REFERENCES especialidades(id),
 CONSTRAINT fk_cita_estado FOREIGN KEY (estado_id) REFERENCES estados_cita(id),
 CONSTRAINT uk_cita_slot UNIQUE (medico_id,fecha_hora_inicio,slot_ocupado),
 CONSTRAINT ck_cita_duracion CHECK (duracion_min>0),
 CONSTRAINT ck_cita_slot CHECK (slot_ocupado IS NULL OR slot_ocupado=1),
 INDEX ix_cita_paciente_inicio (paciente_id,fecha_hora_inicio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
