# HU04 - Recibir recordatorios de citas médicas

## Cómo funciona

1. Una **tarea programada** (`RecordatoriosCitasJob`) revisa cada 5 minutos las citas en estado `AGENDADA` que
   empiezan dentro de las **próximas 24 horas**. Si una cita se agenda con menos de 24 horas de anticipación,
   el recordatorio sale en la siguiente revisión.
2. Cada cita recibe **un recordatorio por correo y otro por SMS**, con el email y el teléfono registrados por el
   paciente. Ambos indican fecha, hora, especialidad y médico, y empiezan con
   *"Te recordamos que tienes una cita médica próxima"*.
3. **Justo antes de enviar** se vuelve a leer la cita. Si fue cancelada, ya empezó o el paciente fue dado de
   baja, no se envía nada.
4. Cada envío queda registrado en `recordatorios_cita` (cita, tipo, canal, estado, destino, texto, detalle del
   error, intentos). La restricción única `(cita, tipo, canal)` evita enviar el mismo recordatorio dos veces.
5. **Si un envío falla**, queda en estado `FALLIDO` con el motivo en `detalleError` y en el log de la API (nivel
   `ERROR`). Se reintenta en las siguientes revisiones hasta 3 intentos por canal. Un canal que falla no impide
   el otro.

| Estado | Significado |
|---|---|
| `ENVIADO` | Entregado al servidor de correo o al proveedor de SMS |
| `SIMULADO` | No hay servidor de correo (`SPRING_MAIL_HOST`) o proveedor de SMS: el mensaje quedó en el log |
| `FALLIDO` | El envío falló; ver `detalleError` |
| `SIN_CONTACTO` | El paciente no tiene registrado el correo o el teléfono |

**SMS:** el proyecto aún no tiene proveedor de SMS, así que se usa `SmsConfig`, que deja el mensaje en el log.
Para conectar uno real basta con declarar un bean que implemente `IEnvioSms`.

**Cancelación:** la HU04 necesita distinguir las citas canceladas, así que incluye una cancelación básica
(`PATCH /citas/{id}/cancelacion`). Pasa la cita a `CANCELADA` y libera el espacio del médico. La historia de
cancelación de citas puede ampliar estas reglas.

## Endpoints (todos cuelgan de `/api`)

| Método | Ruta | Para qué |
|---|---|---|
| POST | `/recordatorios/procesar` | Ejecuta ya la revisión que hace la tarea programada |
| GET | `/citas/{id}/recordatorios` | Recordatorios registrados de la cita (envíos y fallos) |
| PATCH | `/citas/{id}/cancelacion` | Cancela la cita: deja de recibir recordatorios |

`POST /recordatorios/procesar` responde:

```json
{ "mensaje": "Revisión de recordatorios completada", "citasRevisadas": 1,
  "recordatoriosEnviados": 2, "recordatoriosFallidos": 0, "sinDatoDeContacto": 0 }
```

Errores (`{"mensaje": "..."}`): `404` cita no encontrada; `409` la cita ya está cancelada o ya pasó.

## Configuración (`application.properties`)

| Propiedad | Variable de entorno | Por defecto |
|---|---|---|
| `recordatorios.horas-anticipacion` | `RECORDATORIOS_HORAS_ANTICIPACION` | `24` |
| `recordatorios.revision-ms` | `RECORDATORIOS_REVISION_MS` | `300000` (5 min) |
| `recordatorios.max-intentos` | — | `3` |
| `correo.remitente` (comun a todos los correos de la API) | `MAIL_FROM` | `no-responder@doctorya.com` |

## Pruebas

- **Automatizadas:** `src/test/java/com/doctorya/RecordatorioCitaApiTests.java` (`./mvnw test`). El servidor de
  correo y el proveedor de SMS se simulan con Mockito para comprobar el contenido y provocar fallos.
- **JMeter:** `jmeter/HU04_RecordatoriosCitas.jmx`. Crea paciente, médico, especialidad y bloques de atención;
  toma los dos primeros espacios libres que calcula la API (así no depende de la zona horaria del equipo que
  ejecuta JMeter); agenda dos citas, cancela una, procesa los recordatorios y comprueba que solo la activa los
  recibe y que no se duplican.

  ```bash
  jmeter -n -t jmeter/HU04_RecordatoriosCitas.jmx -JHOST=localhost -JPUERTO=8081 \
         -l resultados.jtl -e -o reporte-html
  ```
