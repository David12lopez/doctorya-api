# HU08 - Editar información del perfil del paciente

## Cómo funciona

1. El paciente consulta su perfil y puede modificar **nombres, apellidos, email, teléfono y dirección**.
   El tipo y número de documento y la fecha de nacimiento no se editan desde el perfil.
2. **Solo el titular** puede ver o modificar su perfil. Mientras el proyecto no tenga autenticación, el paciente se
   identifica con el encabezado `X-Paciente-Id` (el mismo enfoque provisional que usa HU12 con `X-Administrador-Id`).
   Cuando exista autenticación, ese id se tomará del usuario autenticado sin cambiar el resto de la lógica.
3. Antes de guardar se valida:
   - nombres, apellidos, email y teléfono son obligatorios; la dirección es opcional (máx. 150 caracteres);
   - el email tiene formato válido (`usuario@dominio.ext`) y no pertenece a otro paciente, activo o dado de baja;
   - el teléfono tiene entre 7 y 10 dígitos.
   Si algo falla, el mensaje indica qué dato corregir; si fallan varios, se listan separados por `; `.
4. Se quitan los espacios al inicio y al final de cada dato. Una dirección vacía se guarda como `null`.
5. Al guardar se responde con un mensaje de confirmación, la lista de campos que cambiaron y el perfil actualizado.
   El cambio se ve de inmediato en `GET /pacientes/{id}/perfil` y en `GET /pacientes/{id}`.

## Endpoints (todos cuelgan de `/api`)

| Método | Ruta | Encabezado | Para qué |
|---|---|---|---|
| GET | `/pacientes/{id}/perfil` | `X-Paciente-Id: {id}` | Consultar el perfil propio |
| PUT | `/pacientes/{id}/perfil` | `X-Paciente-Id: {id}` | Actualizar el perfil propio |

Ejemplo de `PUT`:

```json
{
  "nombres": "Ana María",
  "apellidos": "Gómez Ruiz",
  "email": "ana.maria@correo.com",
  "telefono": "3109876543",
  "direccion": "Carrera 7 # 45-10"
}
```

Respuesta `200`:

```json
{
  "mensaje": "La información del perfil fue actualizada exitosamente",
  "camposActualizados": ["nombres", "apellidos", "email", "telefono", "direccion"],
  "perfil": { "id": 1, "nombres": "Ana María", "apellidos": "Gómez Ruiz", "tipoDocumento": "CC",
              "documento": "1000001", "fechaNacimiento": "1995-04-20", "email": "ana.maria@correo.com",
              "telefono": "3109876543", "direccion": "Carrera 7 # 45-10" }
}
```

Si no cambió nada responde `200` con `"No hay cambios para guardar; el perfil se mantiene igual"`.

## Respuestas de error (`{"mensaje": "..."}`)

| Código | Cuándo |
|---|---|
| 400 | Campo obligatorio vacío, email o teléfono con formato inválido, texto demasiado largo, JSON mal formado |
| 401 | No se envió `X-Paciente-Id` |
| 403 | `X-Paciente-Id` no coincide con el `{id}` del perfil |
| 404 | El paciente no existe o fue dado de baja |
| 409 | El email ya está registrado por otro paciente |

## Pruebas

- **Automatizadas:** `src/test/java/com/doctorya/PerfilPacienteApiTests.java` (`./mvnw test`).
- **JMeter:** `jmeter/HU08_PerfilPaciente.jmx`. Crea dos pacientes, prueba cada criterio y los da de baja al final.
  El servidor se puede cambiar sin editar el plan:

  ```bash
  jmeter -n -t jmeter/HU08_PerfilPaciente.jmx -JHOST=localhost -JPUERTO=8081 \
         -l resultados.jtl -e -o reporte-html
  ```

  Con Docker Compose la API queda en el puerto `API_HOST_PORT` del `.env` (8081 por defecto; 8080 en el CI).
