#!/usr/bin/env bash
# Despliegue ejecutado por .github/workflows/deploy.yml en el servidor remoto.
# No imprime secretos: solo comprueba que existan y los escribe en .env (600).
set -euo pipefail

: "${DEPLOY_PATH:?Falta DEPLOY_PATH}"
REF="${REF:-main}"

REQUERIDAS=(
  SUPABASE_DB_PASSWORD
  SUPABASE_SERVICE_ROLE_KEY
  GEMINI_API_KEY
  SUPABASE_URL
  SUPABASE_JDBC_URL
  SUPABASE_DB_USER
  API_USER
  API_PASSWORD
  API_BASE_URL
  ATELIER_BACKEND_URL
)

for nombre in "${REQUERIDAS[@]}"; do
  if [[ -z "${!nombre:-}" ]]; then
    echo "Falta $nombre en GitHub Secrets/Variables" >&2
    exit 1
  fi
done

if [[ ! -d "$DEPLOY_PATH/.git" ]]; then
  echo "$DEPLOY_PATH no es un clone de Git" >&2
  exit 1
fi

cd "$DEPLOY_PATH"
git fetch --all --prune
if git show-ref --verify --quiet "refs/remotes/origin/$REF"; then
  objetivo="origin/$REF"
else
  objetivo="$REF"
fi
git reset --hard "$objeto"

# Escribe el mismo .env para Spring (EnvironmentFile) y Django (BASE_DIR/.env).
python3 - "$DEPLOY_PATH" <<'PY'
import os
import sys
from pathlib import Path

raiz = Path(sys.argv[1])
nombres = [
    "SPRING_PROFILES_ACTIVE",
    "SUPABASE_URL",
    "SUPABASE_JDBC_URL",
    "SUPABASE_DB_USER",
    "SUPABASE_DB_HOST",
    "SUPABASE_DB_PORT",
    "SUPABASE_DB_NAME",
    "SUPABASE_STORAGE_BUCKET",
    "SUPABASE_DB_PASSWORD",
    "SUPABASE_SERVICE_ROLE_KEY",
    "GEMINI_URL",
    "GEMINI_MODELO_TEXTO",
    "GEMINI_API_KEY",
    "POLLINATIONS_URL",
    "POLLINATIONS_MODELO_IMAGEN",
    "POLLINATIONS_API_KEY",
    "IA_TIMEOUT_SEGUNDOS",
    "IA_DIRECTORIO_IMAGENES",
    "AI_HORDE_URL",
    "AI_HORDE_API_KEY",
    "AI_HORDE_MODELO",
    "AI_HORDE_PASOS",
    "AI_HORDE_ESPERA_MAXIMA_SEGUNDOS",
    "API_USER",
    "API_PASSWORD",
    "API_BASE_URL",
    "ATELIER_BACKEND_URL",
    "ATELIER_BACKEND_IMAGE_TIMEOUT",
    "ATELIER_AI_PROVEEDOR",
    "DJANGO_DEBUG",
    "DJANGO_ALLOWED_HOSTS",
]
contenido = "".join(f"{nombre}={os.environ.get(nombre, '')}\n" for nombre in nombres)
for destino in (raiz / ".env", raiz / "web" / ".env"):
    destino.write_text(contenido, encoding="utf-8")
    destino.chmod(0o600)
PY

cd "$DEPLOY_PATH/backend"
bash ./mvnw -q -DskipTests package

cd "$DEPLOY_PATH/web"
python3 -m venv .venv
.venv/bin/pip install -q --upgrade pip
.venv/bin/pip install -q -r requirements.txt
.venv/bin/python manage.py migrate --noinput

cd "$DEPLOY_PATH"
for plantilla in deploy/systemd/*.service.template; do
  nombre="$(basename "$plantilla" .template)"
  sed "s|@DEPLOY_PATH@|$DEPLOY_PATH|g" "$plantilla" > "/tmp/$nombre"
  sudo install -m 0644 "/tmp/$nombre" "/etc/systemd/system/$nombre"
  rm -f "/tmp/$nombre"
done

sudo systemctl daemon-reload
sudo systemctl enable --now \
  atelier-backend.service atelier-web.service atelier-informe.service
sudo systemctl restart \
  atelier-backend.service atelier-web.service atelier-informe.service

for _ in $(seq 1 30); do
  if curl -fsS http://127.0.0.1:8080/actuator/health >/dev/null 2>&1; then
    echo "Despliegue completado. Backend UP."
    exit 0
  fi
  sleep 2
done

echo "El backend no respondió /actuator/health; revisa journalctl -u atelier-backend" >&2
exit 1
