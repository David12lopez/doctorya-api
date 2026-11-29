-- Tipos de documento acordados.
-- Si el ID ya existe, actualiza sus datos sin duplicar el registro.

INSERT INTO tipos_documento (id, sigla, nombre)
VALUES (1, 'CC', 'Cédula de ciudadanía')
ON DUPLICATE KEY UPDATE
    sigla = 'CC', nombre = 'Cédula de ciudadanía';

INSERT INTO tipos_documento (id, sigla, nombre)
VALUES (2, 'CE', 'Cédula de extranjería')
ON DUPLICATE KEY UPDATE
    sigla = 'CE', nombre = 'Cédula de extranjería';

INSERT INTO tipos_documento (id, sigla, nombre)
VALUES (3, 'PP', 'Pasaporte')
ON DUPLICATE KEY UPDATE
    sigla = 'PP', nombre = 'Pasaporte';

-- Pais disponible inicialmente para registrar telefonos.

INSERT INTO paises_telefono (id, nombre, indicativo_pais)
VALUES (1, 'Colombia', '+57')
ON DUPLICATE KEY UPDATE
    nombre = 'Colombia', indicativo_pais = '+57';