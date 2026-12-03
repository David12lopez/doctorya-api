# HU12 - Pruebas de acceso y protección de información (T-60 y T-61)

Fecha de ejecución: 2026-12-03. Entorno: API en Docker (`docker compose`) con MySQL 8.4 y las 10 migraciones de Flyway (V1–V10).

## Alcance y límites

- **T-60 (acceso):** quién puede gestionar roles y accesos, y qué reglas protegen a la plataforma.
- **T-61 (protección de la información):** trazabilidad, integridad, entradas maliciosas y concurrencia.
- **Límite conocido:** todavía no hay autenticación. El administrador llega en el encabezado `X-Administrador-Id`,
  que cualquiera podría escribir, y el resto de módulos aún no consulta los permisos. Por eso no se prueba que un
  profesional desactivado no entre a otras pantallas ni que se pueda falsificar el encabezado. Se probará cuando
  exista la historia de autenticación.

## Cómo repetirlas

1. Con la API arriba y la base con el médico 1 (`ADMINISTRADOR`, activo) y el médico 2 (`MEDICO`, activo).
2. `bash docs/HU12_pruebas_api.sh`. Crea médicos temporales con documento y correo únicos por corrida, así que se puede repetir. Como `DELETE /medicos` es una baja lógica, esos médicos quedan inactivos.

Además hay 21 pruebas automáticas en `AccesoApiTests` (`./mvnw test`); la suite completa tiene 183.

## Resultados T-60 (acceso)

| Id | Prueba | Esperado y obtenido | Estado |
|---|---|---|---|
| T60-1 | rol sin encabezado | esperado 400, obtenido 400 | Pasó |
| T60-2 | encabezado de medico no administrador | esperado 403, obtenido 403 | Pasó |
| T60-3 | administrador desactivado | esperado 403, obtenido 403 | Pasó |
| T60-4 | administrador inexistente | esperado 403, obtenido 403 | Pasó |
| T60-5 | desactivar al ultimo administrador | esperado 409, obtenido 409 | Pasó |
| T60-6 | quitar rol al ultimo administrador | esperado 409, obtenido 409 | Pasó |
| T60-7 | activar acceso de medico sin rol | esperado 409, obtenido 409 | Pasó |
| T60-8 | cambiar rol de medico inexistente | esperado 404, obtenido 404 | Pasó |
| T60-9 | segundo primer administrador sin encabezado | esperado 400, obtenido 400 | Pasó |
| T60-10 | desactivar a un administrador habiendo otro activo | esperado 200, obtenido 200 | Pasó |
| T60-11a | mismo rol otra vez: respuesta | esperado 200, obtenido 200 | Pasó |
| T60-11b | mismo rol otra vez: sin registro nuevo en auditoria | esperado 26, obtenido 26 | Pasó |

## Resultados T-61 (protección de la información)

| Id | Prueba | Esperado y obtenido | Estado |
|---|---|---|---|
| T61-1a | cambio valido agrega un registro | esperado 27, obtenido 27 | Pasó |
| T61-1b | registro con quien, cuando, valor anterior y nuevo | esperado ok, obtenido ok | Pasó |
| T61-2a | intentos rechazados no dejan rastro | esperado 27, obtenido 27 | Pasó |
| T61-2b | intentos rechazados no alteran datos | esperado ok, obtenido ok | Pasó |
| T61-3 | PUT /auditoria/permisos no existe | esperado 405, obtenido 405 | Pasó |
| T61-3 | DELETE /auditoria/permisos no existe | esperado 405, obtenido 405 | Pasó |
| T61-3 | POST /auditoria/permisos no existe | esperado 405, obtenido 405 | Pasó |
| T61-3 | PATCH /auditoria/permisos no existe | esperado 405, obtenido 405 | Pasó |
| T61-4a | filtro por medico | esperado ok, obtenido ok | Pasó |
| T61-4b | filtro por rango de fechas (hoy) | esperado ok, obtenido ok | Pasó |
| T61-4c | rango sin cambios devuelve lista vacia | esperado 200|[], obtenido 200|[] | Pasó |
| T61-5 | id malicioso '1'%20OR%20'1'='1' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-5 | id malicioso '-1' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-5 | id malicioso '0' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-5 | id malicioso '99999999999999999999' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-5 | id malicioso 'abc' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-5 | id malicioso '1;DROP%20TABLE%20medicos' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '{' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '[]' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '{"rolId":"x"}' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '{"rolId":null}' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '{"rolId":-3}' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-6 | cuerpo '{"rolId":2,"extra":"x","admin":true}' sin error 500 | esperado ok, obtenido ok | Pasó |
| T61-7 | errores sin detalles internos | esperado 0, obtenido 0 | Pasó |
| T61-8a | dar de baja a un medico con acceso | esperado ok, obtenido ok | Pasó |
| T61-8b | auditoria conservada tras la baja del medico | esperado 29, obtenido 29 | Pasó |
| T61-8c | un medico dado de baja no puede gestionar permisos | esperado 403, obtenido 403 | Pasó |
| T61-9 | concurrencia, intento 1: queda al menos un administrador activo | esperado ok, obtenido ok | Pasó |
| T61-9 | concurrencia, intento 2: queda al menos un administrador activo | esperado ok, obtenido ok | Pasó |
| T61-9 | concurrencia, intento 3: queda al menos un administrador activo | esperado ok, obtenido ok | Pasó |
| T61-9 | concurrencia, intento 4: queda al menos un administrador activo | esperado ok, obtenido ok | Pasó |
| T61-9 | concurrencia, intento 5: queda al menos un administrador activo | esperado ok, obtenido ok | Pasó |

## Hallazgo corregido: carrera al desactivar administradores

La prueba T61-9 desactiva a la vez a los dos únicos administradores, cada uno con el identificador del otro.

- **Antes del arreglo:** en 3 de 5 intentos quedaron **cero administradores activos**, porque las dos peticiones
  comprobaban a la vez que "había otro" y las dos desactivaban. Sin un administrador activo nadie puede gestionar
  permisos desde la API (solo se recupera asignando como primer administrador a otro profesional).
- **Corrección:** `AccesoServiceImpl.cambiarRol` y `cambiarAcceso` bloquean la fila del rol `ADMINISTRADOR`
  (`IRolRepository.bloquearPorNombre`, bloqueo pesimista) como primera operación. Los cambios de roles y accesos se
  serializan y la segunda petición ve el estado ya modificado: responde 403 (su administrador quedó inactivo) o 409.
- **Después:** 20 carreras seguidas sin ningún caso de plataforma sin administrador ni de dos peticiones aceptadas.
  La prueba automática `dosDesactivacionesSimultaneasNoDejanLaPlataformaSinAdministrador` lo vigila.

## Observaciones

- `GET /medicos/1;DROP TABLE medicos/acceso` responde 200: Spring descarta lo que va después de `;` en la ruta y
  atiende el médico 1. No ejecuta SQL; la tabla `medicos` sigue intacta.
- Dar de baja a un médico no elimina su registro de acceso (antes se borraba en cascada); la auditoría tampoco se toca.
- Los cambios de rol repetidos (mismo rol) responden 200 pero no generan registro de auditoría.
- Un administrador inactivo no puede reactivarse a sí mismo. Si todos quedaran inactivos, se recupera asignando el rol
  administrador a otro profesional sin encabezado (arranque del primer administrador).

## Hallazgo corregido: médicos dados de baja

`main` cambió `DELETE /medicos/{id}` a una **baja lógica** (`medicos.activo = false`). Mi regla de administrador solo miraba
`acceso_medico.activo`, así que un administrador dado de baja como médico seguía pudiendo gestionar permisos y contaba
para la regla del último administrador.

- **Corrección:** un administrador es "vigente" si su acceso está activo **y** el médico no está dado de baja
  (`IAccesoMedicoRepository.esAdministradorVigente` y `contarAdministradoresVigentesExcepto`).
- **Efecto:** un administrador dado de baja recibe 403, no cuenta como "otro administrador" y, si no queda ninguno
  vigente, se puede arrancar uno nuevo sin encabezado. La prueba T61-8c y 4 pruebas automáticas lo cubren.
- **Pendiente de decidir con el equipo:** al dar de baja al último administrador, la plataforma queda sin ninguno vigente
  hasta que se arranque otro. La baja la implementa `MedicoServiceImpl`, que no se modificó.
