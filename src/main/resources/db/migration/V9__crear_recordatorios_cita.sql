-- V9: recordatorios de citas médicas (HU04).

-- Estado para las citas canceladas: no reciben recordatorios (criterio 6).
INSERT INTO estados_cita (id, nombre)
SELECT 2, 'CANCELADA' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM estados_cita WHERE id = 2);

CREATE TABLE recordatorios_cita (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cita_id BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    canal VARCHAR(10) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    destino VARCHAR(254) NULL,
    contenido VARCHAR(1000) NULL,
    detalle_error VARCHAR(500) NULL,
    intentos INT NOT NULL,
    fecha_registro DATETIME(6) NOT NULL,
    CONSTRAINT uk_recordatorio_cita_tipo_canal UNIQUE (cita_id, tipo, canal),
    CONSTRAINT fk_recordatorio_cita FOREIGN KEY (cita_id) REFERENCES citas(id_cita) ON DELETE CASCADE,
    INDEX ix_recordatorio_estado (estado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
