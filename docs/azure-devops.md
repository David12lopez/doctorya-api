# Pipelines en Azure DevOps

El repositorio tiene dos pipelines de Azure DevOps en la carpeta `azure-pipelines/`:

| Pipeline | Archivo | Cuándo corre | Qué hace |
|---|---|---|---|
| **Despliegue** | `azure-pipelines/despliegue.yml` | Cada cambio que llega a `main` | Compila con Java 25, ejecuta las pruebas automatizadas, publica sus resultados y despliega por SSH en el servidor Lightsail (el mismo de `docs/despliegue-lightsail.md`). Al final comprueba que la API responde. |
| **Pruebas JMeter** | `azure-pipelines/pruebas-jmeter.yml` | Cada PR hacia `main` y cada cambio en `main` | Levanta la API y MySQL con Docker Compose, ejecuta **todos** los planes `jmeter/*.jmx`, publica el **reporte HTML** de cada plan y muestra cada petición en la pestaña **Tests**. |

El despliegue usa el mismo procedimiento que el job de GitHub Actions: `git pull` + `docker compose up -d --build` en
`~/doctorya-api` del servidor.

## Quién hace qué

| Paso | Quién |
|---|---|
| Crear la organización y el proyecto en Azure DevOps | Una persona del equipo |
| Autorizar la app de Azure Pipelines en el repositorio de GitHub | El dueño del repositorio (David) |
| Crear la conexión SSH y el grupo de variables | Quien tenga la llave `.pem` del servidor |

## 1. Organización y proyecto

1. Entra a <https://dev.azure.com> con tu cuenta (Microsoft o GitHub) y crea una **organización**.
2. Crea un **proyecto** llamado `DoctorYa` (visibilidad privada).
3. **Paralelismo gratuito.** Las organizaciones nuevas no pueden ejecutar pipelines en los agentes de Microsoft
   hasta que lo solicitan. Pide el cupo gratuito en <https://aka.ms/azpipelines-parallelism-request>
   (*private project*, 1 parallel job). Microsoft suele aprobarlo en 2 o 3 días hábiles, así que **pídelo primero**.
   Mientras tanto, el error al ejecutar es: *"No hosted parallelism has been purchased or granted"*.

## 2. Crear los pipelines desde los YAML del repositorio

Repite estos pasos para cada archivo:

1. **Pipelines → New pipeline → GitHub (YAML)**.
2. Autoriza a Azure Pipelines en GitHub y elige `David12lopez/doctorya-api`. GitHub pedirá instalar la app
   **Azure Pipelines** en el repositorio: si no eres administrador del repo, GitHub le envía la solicitud a David,
   que debe aprobarla.
3. **Existing Azure Pipelines YAML file** → rama `main` → ruta `/azure-pipelines/despliegue.yml`
   (y luego `/azure-pipelines/pruebas-jmeter.yml`).
4. Despliega el botón **Run** y elige **Save** (no lo ejecutes todavía).
5. En el pipeline guardado: **⋮ → Rename/move** y ponle `DoctorYa - Despliegue` o `DoctorYa - Pruebas JMeter`.

## 3. Conexión SSH al servidor Lightsail (solo para el despliegue)

1. **Project settings → Service connections → New service connection → SSH**.
2. Datos:

   | Campo | Valor |
   |---|---|
   | Host name | IP pública del servidor Lightsail |
   | Port number | `22` |
   | User name | `ubuntu` |
   | Private key | **Todo** el contenido del `.pem`, incluidas las líneas `-----BEGIN…` y `-----END…` |
   | Service connection name | `lightsail-doctorya` (exactamente este nombre; lo usa el YAML) |

3. Marca **Grant access permission to all pipelines** o autorízala en la primera ejecución.

## 4. Grupo de variables

1. **Pipelines → Library → + Variable group**.
2. Nombre: `doctorya-lightsail` (exactamente este nombre).
3. Variable `SERVER_HOST` = IP pública del servidor (por ejemplo `3.85.12.34`).
4. En **Pipeline permissions**, permite el acceso a los dos pipelines.

## 5. Entorno de despliegue

La primera ejecución del pipeline de despliegue crea el entorno **`doctorya-lightsail`** (*Pipelines → Environments*),
con el historial de despliegues. Si el equipo quiere que alguien apruebe antes de desplegar:
**Environments → doctorya-lightsail → ⋮ → Approvals and checks → Approvals**.

## 6. Ver el reporte de JMeter

En cada ejecución del pipeline de pruebas:

- **Pestaña Tests:** una prueba por petición de JMeter, agrupadas por plan. Si una falla, muestra el código HTTP, la
  URL y el motivo de la aserción.
- **Artefacto `reporte-jmeter-html`:** en el resumen de la ejecución, *Related → published* → descarga
  `reporte-jmeter-html` y abre `index.html`. Tiene un enlace al reporte HTML de JMeter de cada plan
  (tiempos de respuesta, errores, percentiles, gráficos).
- **Artefacto `resultados-jmeter-crudos`:** los `.jtl` y los logs de JMeter, para revisar un fallo con detalle.

**Opcional: ver el reporte dentro de Azure.** Instala en la organización la extensión
[Publish HTML Reports](https://marketplace.visualstudio.com/items?itemName=LakshayKaushik.PublishHTMLReports) y
ejecuta el pipeline con la opción *Mostrar el reporte en una pestaña* marcada. Sin la extensión deja esa opción
desmarcada (es lo predeterminado); si la marcas sin tenerla, el pipeline no arranca.

## 7. Probar la API desplegada en el servidor

Por defecto JMeter corre contra una API levantada con Docker dentro del agente (base limpia en cada ejecución).
Para probar la API ya desplegada: **Run pipeline → Contra qué API ejecutar JMeter → `servidor`**.

> ⚠️ Contra el servidor, los planes crean pacientes, médicos y citas de prueba en esa base de datos.

## Convivencia con GitHub Actions

El job **Desplegar en Lightsail** de `.github/workflows/cicd.yml` también despliega cada cambio en `main`. Si los dos
quedan activos, el servidor recibe dos `docker compose up --build` casi al mismo tiempo. Con 1 GB de RAM eso puede
hacer fallar uno de los builds. El equipo debe elegir cuál despliega:

- **Que despliegue Azure DevOps:** borra los secretos `SERVER_HOST` y `SERVER_SSH_KEY` de GitHub. El job de GitHub
  se omite solo y los demás jobs (pruebas, JMeter y Flyway) siguen validando los PRs.
- **Que despliegue GitHub Actions:** quita el stage `Desplegar` de `azure-pipelines/despliegue.yml` o desactiva el
  trigger de ese pipeline.
