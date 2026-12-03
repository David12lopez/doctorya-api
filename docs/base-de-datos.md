# Base de datos y migraciones (Flyway)

El esquema de MySQL se versiona con [Flyway](https://flywaydb.org/). Los scripts están en
`src/main/resources/db/migration` y la API los aplica **sola al arrancar**. Ya no existe `db/init.sql`
ni hay que ejecutar scripts a mano: todos los equipos terminan con el mismo esquema.

## Cómo funciona

- Cada cambio de la base es un archivo `V<n>__<descripcion>.sql` (por ejemplo `V4__crear_horarios_medico.sql`).
- Flyway guarda en la tabla `flyway_schema_history` qué versiones ya se aplicaron y ejecuta solo las nuevas.
- Hibernate está en `ddl-auto=validate`: nunca modifica la base, pero la API **no arranca** si una entidad
  no coincide con las tablas (columna faltante, tipo distinto, etc.).
- Las pruebas automáticas usan H2 en memoria con el esquema generado por Hibernate; Flyway va desactivado ahí.

| Versión | Archivo | Contenido |
|---|---|---|
| V1 | `V1__crear_catalogos_y_medicos.sql` | Tipos de documento (CC, CE, PP), países, médicos (HU10) |
| V2 | `V2__crear_pacientes.sql` | Tipos TI y RC, pacientes (HU07) |
| V3 | `V3__crear_lista_espera.sql` | Especialidades, lista de espera, horarios liberados, ofertas (HU06) |
| V4 | `V4__pacientes_baja_logica.sql` | Baja lógica de pacientes: columnas `activo` y `fecha_baja` |
| V5 | `V5__crear_medico_especialidad.sql` | Especialidades de cada médico (HU11) |
| V6 | `V6__crear_horarios_atencion.sql` | Horarios de atención semanales de cada médico (HU11) |
| V7 | `V7__crear_tablas_citas_y_estados_cita.sql` | Estados de cita y citas agendadas (HU01) |
| V8 | `V8__inactivacion_de_medico.sql` | Columna `activo` de médicos (HU01) |
| V9 | `V9__crear_recordatorios_cita.sql` | Estado `CANCELADA` y recordatorios enviados por cita (HU04) |
| V10 | `V10__permisos_y_acceso_medico.sql` | Roles, permisos, acceso y auditoría del personal médico (HU12) |
| V11 | `V11__crear_registros_medicos.sql` | Registros médicos versionados de los pacientes (HU09) |
| V12 | `V12__asistencia_citas.sql` | Estados `ASISTIDA` y `NO_ASISTIO` y registro de asistencia por cita (HU05) |

## Reglas del equipo

1. **Nunca se edita una migración que ya llegó a `main`.** Flyway guarda su checksum y la API se negaría a
   arrancar. Un cambio nuevo es un archivo nuevo.
2. **Una migración por cambio**, con nombre `V<siguiente número>__descripcion_en_minusculas.sql`.
3. **Si dos ramas crean el mismo número**, el conflicto se ve en el PR: quien mergea segundo renumera su archivo.
4. Escribir en la migración solo SQL de MySQL y definir `ENGINE`, `CHARSET` y `COLLATE` como en las existentes.
5. Al cambiar una entidad (`@Entity`), crear en el mismo PR la migración que corresponda.

## Primera vez después de este cambio (solo una vez)

Las bases creadas con el antiguo `init.sql` (o con scripts manuales) no tienen historial de Flyway y pueden
tener un esquema distinto según la rama de cada persona. Para que todos partan del mismo punto, recrear la
base local una sola vez (se pierden los datos de prueba locales):

```bash
docker compose down -v
docker compose up -d --build
```

Si la API detecta una base con tablas pero sin historial de Flyway, no arranca y lo indica en el log.

## Verificación automática

El job `base-de-datos` del pipeline (`.github/workflows/cicd.yml`; lo recomendó el docente: verificar la integridad de la
base antes de que alguien aplique cambios) corre en cada PR y en cada push a `main`, después de las pruebas. Levanta un MySQL limpio, arranca la API para que Flyway aplique todas las migraciones y Hibernate
valide el esquema, comprueba que todas quedaron aplicadas sin fallos y vuelve a arrancar la API para confirmar
que las migraciones no se repiten ni fallan.

## Crear una migración nueva

1. Crear `src/main/resources/db/migration/V4__<descripcion>.sql` con el SQL del cambio.
2. Actualizar la entidad correspondiente.
3. Levantar la API (`docker compose up -d --build`) y confirmar en el log que Flyway aplicó la versión.
4. Correr `./mvnw test`.
