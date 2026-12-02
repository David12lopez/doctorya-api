# HU06 - Gestionar listas de espera de citas médicas

Rama: `HU06-lista-espera` (sale de `HU07-crear-perfil-paciente`, porque necesita la tabla `pacientes`).

## Cómo funciona

1. El paciente se inscribe en la lista eligiendo **especialidad** y, si quiere, un **médico**.
   Si no elige médico, acepta cualquiera de esa especialidad.
2. La lista se ordena por **fecha de inscripción** (primero en llegar, primero en ser atendido).
3. Cuando se libera un horario (por ejemplo, alguien cancela una cita), se registra en
   `POST /api/listas-espera/horarios-liberados`. El sistema busca al primer paciente de la lista
   que sirva (misma especialidad y mismo médico, o sin médico preferido) y le envía la oferta.
4. El paciente recibe un correo con la especialidad, el médico, la fecha y hora y las
   instrucciones para **aceptar** o **rechazar** antes de la fecha límite.
5. Si acepta, sale de la lista (estado `ASIGNADA`) y el horario queda `ASIGNADO`.
6. Si rechaza o no responde a tiempo, el horario pasa al siguiente paciente.
   Quien rechazó o no respondió **conserva su lugar** en la lista para próximos horarios.
7. Si se registra un horario y no hay nadie en espera, queda `DISPONIBLE`; cuando alguien se
   inscriba en esa especialidad se le ofrece de inmediato.

## Endpoints

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/api/especialidades` | Catálogo de especialidades |
| POST | `/api/listas-espera` | Inscribir paciente `{pacienteId, especialidadId, medicoId?}` |
| GET | `/api/listas-espera?especialidadId=&medicoId=` | Lista en orden, con posición |
| GET | `/api/listas-espera/{id}` | Ver una solicitud |
| DELETE | `/api/listas-espera/{id}` | El paciente se retira de la lista |
| POST | `/api/listas-espera/horarios-liberados` | Registrar horario libre `{medicoId, especialidadId, fechaHora}` |
| GET | `/api/listas-espera/ofertas/{id}` | Ver una oferta |
| POST | `/api/listas-espera/ofertas/{id}/aceptar` | Paciente acepta |
| POST | `/api/listas-espera/ofertas/{id}/rechazar` | Paciente rechaza |

Colección de Postman: `postman/HU06_lista_espera.postman_collection.json`.

## Criterios de aceptación

| # | Dónde se cumple |
|---|---|
| 1 | `POST /api/listas-espera` |
| 2 | `especialidadId` obligatorio y `medicoId` opcional; catálogo en `/api/especialidades` |
| 3 | Se guarda `fecha_inscripcion` y el paciente; la respuesta muestra sus datos |
| 4 | Orden por `fecha_inscripcion` y `id`; campo `posicion` |
| 5 | `buscarCandidatos` en `SolicitudListaEsperaRepository` |
| 6 | `NotificacionService` (correo) |
| 7 | El correo trae horario, médico, fecha límite y las rutas para aceptar o rechazar |
| 8 | `/ofertas/{id}/aceptar` y `/ofertas/{id}/rechazar` |
| 9 | Rechazo inmediato o `VencimientoOfertasJob` (revisa cada minuto las ofertas vencidas) |
| 10 | Al aceptar, la solicitud pasa a `ASIGNADA` y sale de la lista |

## Configuración

En `application.properties`:

- `listaespera.minutos-para-responder` (por defecto 1440 = 24 horas). Variable: `LISTA_ESPERA_MINUTOS_RESPUESTA`.
- `listaespera.url-base`: dirección que aparece en el correo. Variable: `API_URL_BASE`.
- Correo real: definir `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`,
  `SPRING_MAIL_PASSWORD` (por ejemplo, Gmail con contraseña de aplicación o Mailtrap).
  **Sin `SPRING_MAIL_HOST` el correo no se envía y el mensaje aparece en el log de la API**
  (canal `SIMULADA`), así se puede probar en local. Si la API corre en Docker, esas variables
  también hay que agregarlas en `environment` del servicio `api` de `docker-compose.yml`.

## Base de datos

Tablas nuevas: `especialidades` (con 6 especialidades cargadas), `lista_espera`,
`horarios_liberados` y `ofertas_lista_espera`. Están al final de `db/init.sql`.

Quien ya tenga el contenedor de MySQL creado debe ejecutar una vez (requiere que ya exista
la tabla `pacientes` de HU07):

```bash
docker exec -i nombreContenedor sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE"' < db/migraciones/HU06_lista_espera.sql
```

## Pendiente / acuerdos con el equipo

- **Módulo de citas**: todavía no existe. Cuando se construya, al cancelar una cita debe llamar a
  `ListaEsperaService.registrarHorarioLiberado(...)`, y al aceptar una oferta debe crear la cita
  con los datos de la oferta (médico, fecha y hora, paciente).
- **Médico ↔ especialidad**: hoy el médico no tiene especialidad (solo `formacion` en texto libre),
  así que no se valida que el médico elegido pertenezca a la especialidad.
- **SMS**: el criterio pide correo o SMS; se implementó correo. SMS requiere un proveedor (Twilio, etc.).
- **Seguridad**: los enlaces de aceptar/rechazar no llevan token; cuando haya autenticación
  conviene validar que quien responde sea el paciente de la oferta.
