# HU11 - Asignar especialidades y horarios de atención al personal médico

## Cómo funciona

1. Un médico puede tener **una o varias especialidades** (`medico_especialidad`).
2. Cada médico tiene una **plantilla semanal** de bloques de atención (`horarios_atencion`): día de la semana
   (1 lunes a 7 domingo), hora de inicio, hora de fin y duración de cada cita en minutos (30 por defecto).
   Puede haber varios bloques el mismo día (por ejemplo mañana y tarde).
3. Los **espacios disponibles no se guardan**: se calculan expandiendo los bloques a fechas y quitando los que
   ya tienen una cita activa o que ya pasaron.
4. Reglas de un bloque: la hora de fin es mayor que la de inicio, el bloque es múltiplo exacto de la duración,
   no cruza la medianoche y no se cruza con otro bloque del mismo médico y día.
5. No se puede **modificar ni eliminar** un bloque que tenga citas futuras activas (responde `409`).
6. Al eliminar a un médico se eliminan sus especialidades asignadas y sus horarios.

## Endpoints (todos cuelgan de `/api`)

| Método | Ruta | Para qué |
|---|---|---|
| PUT | `/medicos/{id}/especialidades` | Reemplaza las especialidades del médico `{"especialidadIds":[1,2]}` |
| GET | `/medicos/{id}/especialidades` | Especialidades del médico |
| GET | `/especialidades/{id}/medicos` | Médicos que tienen la especialidad |
| POST | `/medicos/{id}/horarios` | Crea un bloque `{"diaSemana":1,"horaInicio":"08:00","horaFin":"12:00","duracionCitaMin":30}` |
| GET | `/medicos/{id}/horarios` | Bloques del médico, ordenados por día y hora |
| PUT | `/medicos/{id}/horarios/{horarioId}` | Modifica un bloque |
| DELETE | `/medicos/{id}/horarios/{horarioId}` | Elimina un bloque |
| GET | `/disponibilidad?especialidadId=&medicoId=&desde=&hasta=` | Espacios libres (rango máximo de 31 días) |

`/disponibilidad` responde `{"mensaje": ..., "espacios": [...]}`. El `mensaje` solo trae texto cuando no hay ningún
espacio. Se debe indicar la especialidad, el médico o ambos; `desde` y `hasta` (formato `2026-12-14`) son obligatorios.
Cada espacio trae `medicoId`, `medico`, `inicio` y `fin`; `especialidadId` y `especialidad` solo vienen si se filtró
por especialidad.

## Contrato con el módulo de citas (HU01)

Para agendar, el módulo de citas usa `IDisponibilidadService`:

- `esHorarioHabilitado(medicoId, especialidadId, inicio)`: el médico tiene la especialidad y la hora cae en un
  espacio válido de uno de sus bloques (dentro del bloque, alineada con la duración y que termine antes del fin).
  No revisa si ya hay una cita en ese espacio.
- `duracionDelEspacio(medicoId, inicio)`: duración en minutos para guardarla en la propia cita (`duracion_min`).

Para saber qué espacios están ocupados, HU11 usa el puerto `IOcupacionCitas`. Mientras no exista el módulo de citas,
`OcupacionCitasConfig` registra una implementación que indica que no hay citas ocupadas. Cuando exista la tabla
`citas`, se declara un bean que implemente `IOcupacionCitas` (el de por defecto deja de crearse) con:

- `iniciosOcupados`: horas de inicio de las citas activas del médico en un rango.
- `hayCitasFuturasEnBloque`: si hay citas activas futuras dentro de un bloque semanal.

La tabla `citas` debe tener al menos `medico_id`, `especialidad_id`, `paciente_id`, `fecha_hora_inicio`,
`duracion_min` y `estado`. Para impedir la doble reserva se recomienda una columna `slot_ocupado` (1 si la cita está
activa, `NULL` si se cancela) con una restricción única sobre `(medico_id, fecha_hora_inicio, slot_ocupado)`; MySQL
permite varios `NULL`, así que una cita cancelada libera el espacio.

## Fuera de alcance por ahora
Festivos, vacaciones y zonas horarias.

## Pruebas con Postman
La colección `postman/HU11_horarios_y_especialidades.postman_collection.json` recorre los 10 criterios de aceptación (carpetas 1 a 3) y
crea sus propios datos (carpeta 0, con valores únicos). Se corre completa con *Run collection*; `baseUrl` vale `http://localhost:8081`.
Valida, entre otros: asignar especialidades, horarios sin cruces, que los horarios aparezcan en la disponibilidad y que no se pueda
agendar fuera del horario del médico ni eliminar un horario con citas futuras.

## Pruebas con JMeter
El plan `jmeter/HU11_HorariosYEspecialidades.jmx` (25 peticiones, 43 aserciones) recorre los 10 criterios, igual que la colección de Postman,
y lo ejecuta el pipeline junto con los demás planes. Crea sus datos con valores únicos, calcula las fechas (la cita se agenda en el día de
hoy más 2) y al final cancela la cita y elimina el horario, el médico y el paciente.
Para correrlo: `jmeter -n -t jmeter/HU11_HorariosYEspecialidades.jmx -JHOST=localhost -JPUERTO=8080 -l resultado.jtl`.
