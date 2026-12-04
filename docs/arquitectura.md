# Convenciones de arquitectura

Resumen de cómo se organiza el código y de las reglas que el equipo sigue al añadir funcionalidad.

## Capas
`controllers` → `services` (interfaz `I*Service` + `*ServiceImpl`) → `repositories`. Los controladores solo traducen HTTP a llamadas del servicio;
la lógica de negocio vive en los servicios; `entities` son el modelo persistente y `dtos` el contrato de la API.

## Reglas
1. **La API no expone entidades.** Los controladores reciben y devuelven DTOs (`*Request` / `*Response`). La conversión está en `mappers/`
   (ejemplo: `PacienteMapper`).
2. **Los servicios no saben de HTTP.** No lanzan `ResponseStatusException`; lanzan excepciones de negocio del paquete `exception`:

   | Excepción | Código |
   |---|---|
   | `RecursoNoEncontradoException` | 404 |
   | `SolicitudInvalidaException` | 400 |
   | `ConflictoException` | 409 |
   | `AccesoDenegadoException` | 403 |
   | `NoAutenticadoException` | 401 |

   `ApiExceptionHandler` traduce cada tipo a su código y a `{"mensaje": ...}`. `NegocioException` es `sealed`: si se añade un tipo nuevo, el
   compilador obliga a decidir su código.
3. **Sin números ni textos sueltos para catálogos.** Los estados de una cita son el enum `TipoEstadoCita` (ids 1 a 4 de `estados_cita`);
   un test comprueba que coinciden con las migraciones.
4. **Inyección por constructor** (Lombok `@RequiredArgsConstructor`); nunca `@Autowired` en campos.
5. **Tiempo inyectable:** se usa el `Clock` del contenedor, no `LocalDateTime.now()` directo.
6. **Los módulos se hablan por interfaces o eventos** (`CitaAgendada`, `CitaCancelada`, `OfertaListaEsperaCreada`), no por clases ni repositorios de otro módulo (la lista de espera pregunta a `ICitaService`, no a `ICitaRepository`).
7. **Imports explícitos** (sin `*`).
8. **Paquetes planos por capa:** no hay subpaquetes por módulo (`controllers`, `dtos`, `entities`, `repositories`, `services`, `services/impl`).

## Pendiente conocido
No hay autenticación: el médico o administrador se identifica con los encabezados provisionales `X-Medico-Id` y `X-Administrador-Id`.
