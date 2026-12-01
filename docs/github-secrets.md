# GitHub Secrets y Variables

El equipo no necesita intercambiar claves por chat ni copiar `.env` manualmente.
GitHub las guarda cifradas como **Secrets** y la configuración no sensible como
**Variables**. Los workflows las inyectan como variables de entorno.

> Los Secrets **no se pueden leer de vuelta** desde GitHub. Solo se usan dentro
> de Actions/Codespaces. Para desarrollo local sigue existiendo `.env` (ignorado
> por Git) o un gestor de secretos del equipo.

## Antes de empezar

Rota cualquier credencial que haya pasado por el chat o por un ticket. Las que
se compartieron durante esta sesión son la contraseña de PostgreSQL de Supabase
y la clave de Storage. No las subas a GitHub tal cual.

## Secrets

Los valores se cargan en `Settings → Secrets and variables → Actions → Secrets`
o con `gh`:

```powershell
$repo = 'RV-Leo/proyecto-atelier'

gh secret set SUPABASE_DB_PASSWORD --repo $repo
gh secret set SUPABASE_SERVICE_ROLE_KEY --repo $repo
gh secret set GEMINI_API_KEY --repo $repo
gh secret set POLLINATIONS_API_KEY --repo $repo
gh secret set API_PASSWORD --repo $repo
gh secret set DEPLOY_SSH_KEY --repo $repo
```

Cada comando pide el valor por prompt, así que no queda en el historial. Si ya
tienes la contraseña en el archivo temporal:

```powershell
Get-Content "$env:TEMP\opencode\supabase.pwd" |
  gh secret set SUPABASE_DB_PASSWORD --repo $repo
```

## Variables

Texto plano, sin cifrar. Nunca pongas claves aquí.

```powershell
gh variable set SUPABASE_URL --body 'https://<proyecto>.supabase.co' --repo $repo
gh variable set SUPABASE_JDBC_URL --body 'jdbc:postgresql://<pooler>:5432/postgres?sslmode=require' --repo $repo
gh variable set SUPABASE_DB_USER --body 'postgres.<proyecto>' --repo $repo
gh variable set SUPABASE_DB_HOST --body '<pooler>' --repo $repo
gh variable set SUPABASE_DB_PORT --body '5432' --repo $repo
gh variable set SUPABASE_DB_NAME --body 'postgres' --repo $repo
gh variable set SUPABASE_STORAGE_BUCKET --body 'atelier-media' --repo $repo

gh variable set GEMINI_URL --body 'https://generativelanguage.googleapis.com/v1beta' --repo $repo
gh variable set GEMINI_MODELO_TEXTO --body 'gemini-3.5-flash-lite' --repo $repo
gh variable set POLLINATIONS_URL --body 'https://gen.pollinations.ai/v1' --repo $repo
gh variable set POLLINATIONS_MODELO_IMAGEN --body 'microsoft/mai-image-2.6-flash' --repo $repo
gh variable set IA_TIMEOUT_SEGUNDOS --body '120' --repo $repo
gh variable set IA_DIRECTORIO_IMAGENES --body 'imagenes-diseno' --repo $repo

gh variable set AI_HORDE_URL --body 'https://aihorde.net/api/v2' --repo $repo
gh variable set AI_HORDE_API_KEY --body '0000000000' --repo $repo
gh variable set AI_HORDE_MODELO --body 'stable_diffusion' --repo $repo
gh variable set AI_HORDE_PASOS --body '20' --repo $repo
gh variable set AI_HORDE_ESPERA_MAXIMA_SEGUNDOS --body '260' --repo $repo

gh variable set API_USER --body 'atelier' --repo $repo
gh variable set API_BASE_URL --body 'http://127.0.0.1:8080/api/v1' --repo $repo
gh variable set ATELIER_BACKEND_URL --body 'http://127.0.0.1:8080' --repo $repo
gh variable set ATELIER_BACKEND_IMAGE_TIMEOUT --body '330' --repo $repo
gh variable set ATELIER_AI_PROVEEDOR --body 'backend' --repo $repo
gh variable set DJANGO_DEBUG --body '0' --repo $repo
gh variable set DJANGO_ALLOWED_HOSTS --body '*' --repo $repo

gh variable set DEPLOY_HOST --body '<ip-o-dominio>' --repo $repo
gh variable set DEPLOY_USER --body 'atelier' --repo $repo
gh variable set DEPLOY_PORT --body '22' --repo $repo
gh variable set DEPLOY_PATH --body '/opt/atelier' --repo $repo
```

## Workflows

| Workflow | Cuándo corre | Qué hace |
|---|---|---|
| `.github/workflows/ci.yml` | Push a `main`, PR y antes del deploy | Tests de Spring con PostgreSQL local y tests de Django |
| `.github/workflows/deploy.yml` | Manual (`Run workflow`) | Llama a CI y despliega por SSH |

El deploy es manual a propósito: así no se publica un cambio accidental. Para
habilitarlo automático después, añade un `push` al workflow `deploy.yml`.

## Servidor de destino

El workflow espera un servidor Linux con:

- Git, JDK 21, Python 3.13 con `venv`, `curl` y `sudo` sin contraseña.
- El repo clonado en `DEPLOY_PATH`.
- La llave privada en el Secret `DEPLOY_SSH_KEY` y su pública autorizada en el
  servidor.

`deploy/deploy.sh` hace `git reset --hard` sobre la rama elegida, escribe
`.env` con permisos `600`, compila el backend, instala dependencias de Django,
ejecuta migraciones e instancia los servicios de `deploy/systemd/`.

Para ver los logs:

```bash
journalctl -u atelier-backend -f
journalctl -u atelier-web -f
```

Los secretos aparecen enmascarados en los logs de Actions. Nunca hagas `echo`
de su valor ni guardes un artifact con el `.env`.
