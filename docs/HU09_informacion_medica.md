# HU09 - Registrar y consultar información médica de los pacientes

## Cómo funciona
1. La información médica de un paciente son **registros** de cuatro tipos: `ANTECEDENTE`, `ALERGIA`, `ENFERMEDAD` y `OBSERVACION`, cada uno con su descripción (máximo 1000 caracteres).
2. Cada registro queda **asociado al paciente** y guarda la **fecha** y el **médico responsable**.
3. **Actualizar no sobrescribe:** se crea una versión nueva (versión 2, 3…) y la anterior queda en el historial como no vigente, con su propia fecha y su propio responsable.
4. La consulta normal muestra solo las versiones **vigentes**; el historial de un registro muestra todas, de la más antigua a la más reciente.
5. La información médica **no aparece** en `GET /api/pacientes`: tiene su propia ruta, para proteger la confidencialidad.
6. Un paciente dado de baja conserva su historia médica y se puede consultar, pero no admite registros ni cambios nuevos.

## Acceso (provisional hasta que exista el login)
Cada llamada exige el encabezado **`X-Medico-Id`** con el id de un médico. Su acceso se valida con el módulo de permisos de HU12:

| Operación | Permiso requerido |
|---|---|
| Consultar y ver el historial | `INFO_MEDICA_VER` |
| Registrar y actualizar | `INFO_MEDICA_ESCRIBIR` |

Sin encabezado responde `400`; si el médico no tiene el permiso (rol sin acceso a información médica, como RECEPCION, o acceso desactivado) responde `403`; si no existe, `404`.
**Es provisional:** el encabezado lo puede escribir cualquiera. Cuando exista autenticación, el médico saldrá del token y no del encabezado.

## Endpoints (todos cuelgan de `/api`)
| Método | Ruta | Para qué |
|---|---|---|
| POST | `/pacientes/{pacienteId}/informacion-medica` | Registra `{"tipo":"ALERGIA","descripcion":"Penicilina"}` |
| GET | `/pacientes/{pacienteId}/informacion-medica` | Registros vigentes del paciente |
| PUT | `/pacientes/{pacienteId}/informacion-medica/{registroId}` | Nueva versión `{"descripcion":"..."}` (el tipo no cambia) |
| GET | `/pacientes/{pacienteId}/informacion-medica/{registroId}/historial` | Todas las versiones del registro |

Errores: `400` datos inválidos (tipo desconocido, descripción vacía o de más de 1000 caracteres), `404` paciente o registro inexistente (o de otro paciente), `409` si se intenta actualizar una versión que ya fue reemplazada.

## Base de datos
Migración `V11__crear_registros_medicos.sql`: tabla `registros_medicos` (paciente, tipo, descripción, versión, vigente, registro de origen, fecha y médico responsable).

## Criterios de aceptación
| # | Dónde se cumple |
|---|---|
| 1 y 7 | `GET` de registros vigentes y del historial |
| 2 | Los cuatro tipos de registro |
| 3 | `paciente_id` en cada registro |
| 4 | `PUT`: crea una versión nueva |
| 5 | `fecha_registro` y `medico_id` en cada versión |
| 6 | Validación de tipo y descripción |
| 8 y 9 | Ruta aparte + permisos `INFO_MEDICA_VER` / `INFO_MEDICA_ESCRIBIR` (HU12) |
| 10 | Campo `mensaje` en las respuestas de registrar y actualizar |

## Pendiente
La identificación real del médico (login) y que el médico solo vea a sus propios pacientes.

## Pruebas con Postman
La colección `postman/HU09_informacion_medica.postman_collection.json` cubre los criterios de aceptación: registrar los cuatro tipos,
validaciones, versiones e historial, y el acceso restringido. Antes de correrla defina la variable `administradorId` con el id de un
administrador vigente (HU12); el resto de los datos los crea la carpeta 0. Se corre completa con *Run collection*.
Si todavía no hay ningún administrador, el primero se asigna sin encabezado: cree un médico y envíe `PUT /api/medicos/{id}/rol` con `{"rolId": 1}`.

## Pruebas con JMeter
El plan `jmeter/HU09_InformacionMedica.jmx` (31 peticiones, 81 aserciones) cubre los criterios de aceptación y lo ejecuta el pipeline.
Para el acceso por permisos necesita un administrador vigente (HU12):
- **Sin parámetros** crea el primer administrador, lo que solo funciona en una base **sin** administradores (como la del pipeline).
- **Con `-JADMIN_ID=<id>`** usa ese administrador y se puede repetir en una base que ya tiene uno:
  `jmeter -n -t jmeter/HU09_InformacionMedica.jmx -JHOST=localhost -JPUERTO=8080 -JADMIN_ID=15 -l resultado.jtl`.
Al final elimina los médicos y el paciente de la prueba; el administrador queda.
