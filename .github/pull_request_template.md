## Historia de usuario / tarea
<!-- Clave de Jira, por ejemplo: SCRUM-17 -->

## Qué cambia y por qué
<!-- Describe el problema y la solución en pocas líneas. -->

## Cómo se probó
- [ ] `./mvnw test` pasa en local
- [ ] Probado contra el MySQL de Docker (si toca la base de datos o los endpoints)

## Checklist del equipo
- [ ] La rama sigue el formato `feature/SCRUM-<id>-nombre-del-cambio`
- [ ] El cambio es pequeño y enfocado en una sola cosa
- [ ] Si cambia `db/init.sql`, se avisó al equipo para recrear el volumen de MySQL
- [ ] Hay pruebas para el comportamiento nuevo o corregido
- [ ] No se subieron secretos ni archivos `.env`
