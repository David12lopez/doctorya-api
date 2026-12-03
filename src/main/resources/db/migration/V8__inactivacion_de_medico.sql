-- Los médicos existentes siguen activos y conservan sus datos.
ALTER TABLE medicos ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;