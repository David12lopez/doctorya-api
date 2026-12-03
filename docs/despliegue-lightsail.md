# Despliegue en AWS Lightsail

El pipeline (`.github/workflows/cicd.yml`) tiene un último job, **Desplegar en Lightsail**, que se ejecuta solo cuando algo
se integra a `main` y después de que pasen las pruebas, JMeter y las migraciones. Entra por SSH a una instancia de Lightsail,
actualiza el código y reconstruye la API con Docker Compose. Mientras no existan los secretos `SERVER_HOST` y
`SERVER_SSH_KEY`, el job se omite solo y no rompe nada.

Es el mismo esquema del proyecto base del docente (`material-profesor/ci-cd/guia-github-actions-api-agiles.html`),
adaptado a este repositorio: la rama es `main` y la carpeta del servidor es `~/doctorya-api`.

## Quién hace qué
| Paso | Quién |
|---|---|
| Crear la cuenta de AWS y la instancia | Una sola persona del equipo (pide tarjeta para verificar identidad) |
| Preparar la instancia y levantar la API a mano | La misma persona |
| Crear los secretos en GitHub | Quien administra el repositorio (David) |

## 1. Cuenta de AWS
1. En aws.amazon.com elige **Create an AWS Account** y selecciona el **Free plan**: no cobra y la cuenta se cierra sola a los 6 meses o cuando se acaban los créditos.
2. No pulses *Upgrade plan*. Recomendado: *Billing → Budgets → Create budget* con alerta por correo.

## 2. Crear la instancia de Lightsail
1. En la consola de AWS busca **Lightsail** y pulsa **Create instance**.
2. Ubicación: **Ohio, Zone A (us-east-2a)**. Con el plan gratuito de AWS la cuenta solo puede crear recursos en Ohio (la consola lo avisa); en Virginia la organización de AWS lo bloquea. Plataforma: **Linux/Unix**. Blueprint: **OS Only → Ubuntu 24.04 LTS**.
3. Plan: pestaña **Dual-stack** → **7 USD/mes** (1 GB de RAM, 2 vCPU, 40 GB). Se cobra por hora.
4. Nombre: `doctorya-api`. Deja sin marcar los snapshots automáticos (se cobran aparte).
5. En *SSH key* pulsa **Create custom key**, nómbrala `doctorya-api-key` y **descarga el `.pem`** (solo se descarga una vez; guárdalo fuera del repositorio).
6. **Create instance**. Cuando diga *Running* copia la **Public IPv4**.
7. En la instancia → **Networking → IPv4 Firewall → Add rule**: *Custom*, TCP, puerto **8080**. No restrinjas el puerto 22 (SSH) a tu IP: las máquinas de GitHub cambian de IP en cada ejecución.

### Alternativa: dejar el servidor listo con el script de inicio
En el paso de *Advanced settings → Launch script* se puede pegar un script que hace todo el paso 3 solo (Docker, swap, clonar el repositorio,
`.env` con una clave generada en el servidor y `docker compose up`). Así se levantó la instancia de este proyecto. El progreso queda en
`/var/log/doctorya-setup.log` dentro del servidor, y termina con la línea `DOCTORYA-SETUP-TERMINADO`.

## 3. Preparar la instancia (una sola vez)
Conéctate con el botón **Connect using SSH** de Lightsail (o `ssh -i doctorya-api-key.pem ubuntu@IP`) y ejecuta:

```bash
# Docker, Docker Compose y git
sudo apt update && sudo apt install -y docker.io docker-compose-v2 git
sudo usermod -aG docker ubuntu

# 4 GB de swap: con 1 GB de RAM, MySQL y el build de Maven no caben sin ella
sudo fallocate -l 4G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
free -h        # la fila "Swap" debe mostrar 4.0Gi
exit           # sal y vuelve a entrar para que aplique el grupo docker
```

Vuelve a conectarte y clona el repositorio **una sola vez**:

```bash
git clone https://github.com/David12lopez/doctorya-api.git
cd doctorya-api

# .env de producción: NO está en el repo. Usa una clave propia y larga.
cat > .env <<'EOF'
DB_PASSWORD=CAMBIAR_POR_UNA_CLAVE_LARGA
API_HOST_PORT=8080
API_BIND_ADDRESS=0.0.0.0
EOF

docker compose up -d --build
# espera ~1 minuto (el primer build tarda varios minutos con 1 GB) y prueba:
curl http://localhost:8080/api/bienvenido
```

`API_BIND_ADDRESS=0.0.0.0` hace que la API escuche hacia internet; MySQL sigue publicado solo en `127.0.0.1`, así que no queda expuesto.
Flyway crea todas las tablas al arrancar y aplica las migraciones nuevas en cada despliegue.

Si después de un reinicio de la instancia falla el build por memoria, vuelve a activar la swap: `sudo swapon /swapfile`.

## 4. Secretos en GitHub
En el repositorio: **Settings → Secrets and variables → Actions → New repository secret**. Se crean dos:

| Nombre | Valor |
|---|---|
| `SERVER_HOST` | La IP pública de la instancia, por ejemplo `3.85.12.34` |
| `SERVER_SSH_KEY` | **Todo** el contenido de la llave privada de despliegue, incluidas las líneas `-----BEGIN…` y `-----END…` |

Para copiar la llave completa al portapapeles en Windows (PowerShell):

```powershell
Get-Content "$env:USERPROFILE\.ssh\doctorya-deploy-key" -Raw | Set-Clipboard
```

Los secretos nunca se escriben en el repositorio, en un PR ni en el chat.

## 5. Probar
1. Haz un cambio pequeño y mergéalo a `main` (o ejecuta el workflow manualmente desde la pestaña *Actions*).
2. En *Actions* el job **Desplegar en Lightsail** debe pasar en verde y el último paso confirma que `http://IP:8080/api/bienvenido` responde.
3. Desde tu navegador: `http://IP:8080/api/bienvenido`.

## Problemas frecuentes
| Síntoma | Causa |
|---|---|
| `Permission denied (publickey)` | `SERVER_SSH_KEY` está incompleto (faltan las líneas BEGIN/END) o no es la llave de la instancia |
| `Connection timed out` en SSH | La regla del puerto 22 quedó restringida a una IP: debe ser *Any IPv4 address* |
| `cd: doctorya-api: No such file or directory` | Falta el `git clone` del paso 3 |
| El build termina en `Killed` / código 137 | Falta memoria: revisa que la swap esté activa (`free -h`) |
| La API no responde desde fuera | Falta abrir el puerto 8080 en el firewall de Lightsail o `API_BIND_ADDRESS=0.0.0.0` en el `.env` del servidor |

## Al terminar el curso
Borra la instancia desde la consola de Lightsail para que no siga cobrando.

## Llave exclusiva para el despliegue (recomendado)
En lugar de entregar el `.pem` que descarga Lightsail (la llave de administración de la instancia), se genera una llave aparte solo para GitHub Actions:

```bash
ssh-keygen -t ed25519 -N "" -f ~/.ssh/doctorya-deploy-key -C "github-actions-doctorya-deploy"
# agregar la llave PUBLICA (.pub) al servidor:
cat ~/.ssh/doctorya-deploy-key.pub | ssh -i ~/.ssh/doctorya-api-key.pem ubuntu@IP "cat >> ~/.ssh/authorized_keys"
```

El contenido de la llave **privada** (`doctorya-deploy-key`, sin `.pub`) es el que va en el secreto `SERVER_SSH_KEY`. Si algún día se filtra, basta quitar su
línea de `~/.ssh/authorized_keys` en el servidor, sin tocar la llave principal.

## Avisos
- La API queda publicada por HTTP, sin certificado, y **todavía no tiene autenticación**: cualquiera que conozca la IP puede consultar y modificar datos. Usar solo datos de prueba.
- El puerto 22 queda abierto a cualquier IP porque las máquinas de GitHub cambian de dirección en cada ejecución; por eso se usa una llave dedicada y no contraseña.
- MySQL no se publica hacia internet: solo escucha en `127.0.0.1` dentro del servidor.

