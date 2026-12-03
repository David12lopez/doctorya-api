# HU05 - Registrar asistencia de pacientes a citas médicas

## Cómo funciona
1. El personal médico ve las **citas del día** y marca cada una como `ASISTIO` o `NO_ASISTIO`, con una observación opcional (máximo 255 caracteres).
2. Cada registro queda **asociado a la cita**, que ya guarda el paciente, el médico, la fecha y la hora. Además guarda el médico que lo registró y la fecha del registro.
3. **La cita cambia de estado sola**, en la misma transacción: `ASISTIO` la deja `ASISTIDA` y `NO_ASISTIO` la deja `NO_ASISTIO`.
4. **No se registra dos veces:** una cita ya registrada responde `409`. También responde `409` si la cita está cancelada o si todavía no ha comenzado.
5. La cita se bloquea durante el registro, así que dos registros simultáneos de la misma cita guardan solo uno.
6. Una cita atendida conserva `slot_ocupado = 1`: el horario sigue ocupado. No se modificó código de HU01.
7. Las **citas anteriores** se consultan con su estado de asistencia; las que nunca se registraron salen como `SIN_REGISTRAR`. El historial nunca incluye citas futuras.

## Acceso (provisional hasta que exista el login)
El médico se identifica con el encabezado **`X-Medico-Id`**.

| Operación | Quién puede |
|---|---|
| Registrar asistencia | Solo el médico de la cita. Un médico dado de baja recibe `403`. |
| Consultar el historial propio | Profesional vigente (acceso activo y no dado de baja) con el permiso `AGENDA_VER` de HU12. |
| Consultar el historial de otro profesional | Lo anterior y además `MEDICO_ADMINISTRAR` (rol administrador). |
| Agenda del día | Abierta: no pide encabezado. |

Sin encabezado responde `400`; sin permiso responde `403`. La autorización se evalúa antes de revelar si el médico existe, así que un `403` no permite descubrir ids.
**Es provisional:** el encabezado lo puede escribir cualquiera. Cuando exista autenticación, el médico saldrá del token y no del encabezado.

## Endpoints (todos cuelgan de `/api`)
| Método | Ruta | Para qué |
|---|---|---|
| GET | `/medicos/{medicoId}/citas-del-dia?fecha=2026-12-03` | Citas del médico ese día, sin las canceladas, de la más temprana a la más tardía. Sin `fecha` usa hoy. |
| POST | `/citas/{citaId}/asistencia` | Registra `{"resultado":"ASISTIO","observacion":"Llegó puntual"}`. Responde `201`. |
| GET | `/medicos/{medicoId}/asistencias?desde=&hasta=&resultado=` | Citas anteriores con su asistencia, de la más reciente a la más antigua. `resultado` admite `ASISTIO`, `NO_ASISTIO` o `SIN_REGISTRAR`. |

Errores: `400` encabezado ausente, id inválido, fecha mal formada, `desde` posterior a `hasta`, resultado inválido u observación de más de 255 caracteres; `403` médico que no es el de la cita o sin permiso; `404` cita o médico inexistente; `409` cita ya registrada, cancelada o que aún no ha comenzado.

## Base de datos
Migración `V12__asistencia_citas.sql`:
- Agrega los estados `ASISTIDA` (3) y `NO_ASISTIO` (4) a `estados_cita`, junto a `AGENDADA` (1) y `CANCELADA` (2).
- Crea la tabla `asistencias`: `cita_id` (único), `resultado`, `registrado_por`, `fecha_registro` y `observacion`.

## Criterios de aceptación
| # | Dónde se cumple |
|---|---|
| 1, 3 y 4 | `POST /citas/{id}/asistencia` con `ASISTIO` o `NO_ASISTIO` |
| 2 | `GET /medicos/{id}/citas-del-dia` |
| 5 | `asistencias.cita_id` apunta a la cita, que guarda paciente, médico, fecha y hora |
| 6 | La cita pasa a `ASISTIDA` o `NO_ASISTIO` en la misma transacción |
| 7 | `UNIQUE` en `cita_id`, estado de la cita y bloqueo de la fila |
| 8 | `GET /medicos/{id}/asistencias` con permisos `AGENDA_VER` y `MEDICO_ADMINISTRAR` (HU12) |

## Pendiente
La identificación real del médico (login). El `POST` todavía no exige el permiso `ASISTENCIA_REGISTRAR` de HU12 y la agenda del día sigue abierta.
