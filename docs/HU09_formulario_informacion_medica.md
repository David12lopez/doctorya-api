# HU09 - Diseño del formulario de información médica (T-42)

Diseño de las pantallas con las que el personal médico registra y consulta la información médica de un paciente.
Cada pantalla se apoya en la API que ya está en `main` (ver `HU09_informacion_medica.md`); este documento no agrega endpoints.

## Quién lo usa
Personal médico con acceso activo. Puede **ver** quien tiene el permiso `INFO_MEDICA_VER` y puede **registrar o actualizar**
quien tiene `INFO_MEDICA_ESCRIBIR`. La pantalla solo muestra los botones que el permiso del médico permite.

## Pantalla 1: ficha médica del paciente
Muestra los registros **vigentes**, agrupados por tipo. Llama a `GET /api/pacientes/{id}/informacion-medica`.

```
+----------------------------------------------------------------------+
| Paciente: Ana Gómez            Documento: CC 111222333                |
| Información médica                              [ + Agregar registro ] |
+----------------------------------------------------------------------+
| ALERGIAS                                                              |
|  Penicilina                  v1 · 03/12/2026 · Dra. Laura Pérez       |
|                                         [ Editar ] [ Ver historial ]  |
| ENFERMEDADES                                                          |
|  Hipertensión controlada     v3 · 03/12/2026 · Dr. Carlos Pérez       |
|                                         [ Editar ] [ Ver historial ]  |
| ANTECEDENTES                                                          |
|  (sin registros)                                                      |
| OBSERVACIONES                                                         |
|  Control en 3 meses          v1 · 03/12/2026 · Dra. Laura Pérez       |
+----------------------------------------------------------------------+
```

- Cada fila muestra la descripción, la **versión**, la **fecha** y el **médico responsable** (`version`, `fechaRegistro`, `medico`).
- Un grupo sin registros muestra "sin registros".
- Si el paciente está dado de baja, la ficha se puede consultar pero **no** muestra "Agregar" ni "Editar".

## Pantalla 2: agregar información (formulario de registro)
Llama a `POST /api/pacientes/{id}/informacion-medica`.

```
+--------------------------------------------------+
| Agregar información médica                        |
|                                                    |
| Tipo *            [ Alergia              v ]       |
| Descripción *     +--------------------------+     |
|                   |                          |     |
|                   +--------------------------+     |
|                   0 / 1000 caracteres              |
|                                                    |
|                       [ Cancelar ]  [ Guardar ]    |
+--------------------------------------------------+
```

| Campo | Obligatorio | Regla | Mensaje de error |
|---|---|---|---|
| Tipo | Sí | Lista: Antecedente, Alergia, Enfermedad, Observación | "El tipo de registro es obligatorio" |
| Descripción | Sí | Texto no vacío, máximo 1000 caracteres | "La descripción es obligatoria" / "La descripción no puede superar 1000 caracteres" |

- El botón **Guardar** queda deshabilitado mientras haya errores. El contador de caracteres evita llegar al error del servidor.
- Al guardar, la pantalla muestra el `mensaje` de la respuesta ("Información médica registrada correctamente") y vuelve a la ficha.

## Pantalla 3: actualizar información
Llama a `PUT /api/pacientes/{id}/informacion-medica/{registroId}`.

```
+--------------------------------------------------+
| Actualizar: Hipertensión leve (v1)                |
|                                                    |
| Tipo              Enfermedad   (no se puede cambiar)|
| Descripción *     +--------------------------+     |
|                   | Hipertensión controlada  |     |
|                   +--------------------------+     |
|                                                    |
| i  Se guardará como versión 2. La versión actual   |
|    quedará en el historial.                        |
|                       [ Cancelar ]  [ Guardar ]    |
+--------------------------------------------------+
```

- El tipo se muestra en solo lectura: el API no lo cambia al actualizar.
- Antes de guardar se avisa que **no se sobrescribe**: se crea una versión nueva y la anterior se conserva.
- Si otra persona actualizó el mismo registro mientras tanto, el servidor responde `409`. La pantalla muestra "Este registro ya fue
  actualizado por otra persona" y ofrece **Recargar** para ver la versión vigente.

## Pantalla 4: historial de un registro
Llama a `GET /api/pacientes/{id}/informacion-medica/{registroId}/historial`. Línea de tiempo, de la versión más antigua a la más reciente.

```
+--------------------------------------------------------------+
| Historial: Hipertensión                                       |
|  o v1  03/12/2026 10:15  Dra. Laura Pérez   "Hipertensión leve"      |
|  o v2  03/12/2026 11:40  Dr. Carlos Pérez   "Hipertensión moderada"  |
|  * v3  03/12/2026 12:05  Dra. Laura Pérez   "Hipertensión controlada" (vigente) |
+--------------------------------------------------------------+
```

- La versión vigente se marca; las anteriores son solo lectura.

## Estados de error comunes
| Respuesta del API | Qué muestra la pantalla |
|---|---|
| `400` datos inválidos | El mensaje del servidor junto al campo y sin cerrar el formulario |
| `403` sin permiso | "No tiene permiso para acceder a la información médica" (y se ocultan las acciones) |
| `404` paciente o registro inexistente | "Paciente no encontrado" / "Registro médico no encontrado" y vuelve al listado |
| `409` versión ya reemplazada | Aviso con opción de recargar |
| Error de red o `5xx` | "No se pudo completar la operación, intente de nuevo" sin perder lo escrito |

## Criterios de aceptación que cubre este diseño
| # | Pantalla |
|---|---|
| 1, 7 | Ficha (vigentes) e historial |
| 2, 3 | Formulario de registro: tipo y paciente |
| 4 | Pantalla de actualización: versión nueva |
| 5 | Fecha y médico en cada fila y en el historial |
| 6 | Validaciones del formulario |
| 8, 9 | Acciones visibles según el permiso del médico |
| 10 | Mensaje de confirmación al guardar |

## Nota
Mientras no exista el login, la pantalla enviaría el encabezado provisional `X-Medico-Id`. Cuando haya autenticación, el médico saldrá de la sesión.
