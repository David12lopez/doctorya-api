-- V4: baja lógica de pacientes. Eliminar un paciente lo marca como inactivo y conserva
-- su histórico (lista de espera, ofertas y futuras citas) en lugar de borrarlo.

ALTER TABLE pacientes
    ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN fecha_baja DATETIME(6) NULL;
