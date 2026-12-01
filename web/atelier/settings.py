"""
Configuración de Django para el proyecto ATELIER (módulo web).

Para desarrollo local se usa SQLite y los archivos de medios en disco.
En producción se deben ajustar SECRET_KEY, DEBUG, ALLOWED_HOSTS y el
almacenamiento de medios/estáticos mediante variables de entorno.
"""

import os
from pathlib import Path

# Build paths inside the project like this: BASE_DIR / 'subdir'.
BASE_DIR = Path(__file__).resolve().parent.parent

# Carga opcional de configuración local sin dependencias adicionales. El .env
# real está excluido por Git; las variables del sistema siempre tienen prioridad.
_env_file = BASE_DIR / '.env'
if _env_file.is_file():
    for _line in _env_file.read_text(encoding='utf-8-sig').splitlines():
        _line = _line.strip()
        if not _line or _line.startswith('#') or '=' not in _line:
            continue
        _key, _value = _line.split('=', 1)
        os.environ.setdefault(_key.strip(), _value.strip().strip('"').strip("'"))


# SECURITY WARNING: keep the secret key used in production secret!
SECRET_KEY = os.environ.get(
    'DJANGO_SECRET_KEY',
    'django-insecure-4-^e^619uk(pufqjf+pyy&6&fh8@gi^5iida-n6u$#8fwxbz3w',
)

# SECURITY WARNING: don't run with debug turned on in production!
DEBUG = os.environ.get('DJANGO_DEBUG', '1') == '1'

ALLOWED_HOSTS = [h.strip() for h in os.environ.get('DJANGO_ALLOWED_HOSTS', '*').split(',')]

# Sustituye la respuesta técnica de Django cuando un formulario llega con un
# token CSRF vencido, ausente o distinto al de la cookie del navegador.
CSRF_FAILURE_VIEW = 'core.views.csrf_failure'


# Application definition

INSTALLED_APPS = [
    # Aplicaciones nativas de Django
    'django.contrib.admin',
    'django.contrib.auth',
    'django.contrib.contenttypes',
    'django.contrib.sessions',
    'django.contrib.messages',
    'django.contrib.staticfiles',
    # Módulos de ATELIER (web)
    'core',
    'catalogo',
    'tendencias',
    'disenador',
    'cuentas',
]

MIDDLEWARE = [
    'django.middleware.security.SecurityMiddleware',
    'whitenoise.middleware.WhiteNoiseMiddleware',
    'django.contrib.sessions.middleware.SessionMiddleware',
    'django.middleware.common.CommonMiddleware',
    'django.middleware.csrf.CsrfViewMiddleware',
    'django.contrib.auth.middleware.AuthenticationMiddleware',
    'django.contrib.messages.middleware.MessageMiddleware',
    'django.middleware.clickjacking.XFrameOptionsMiddleware',
]

ROOT_URLCONF = 'atelier.urls'

TEMPLATES = [
    {
        'BACKEND': 'django.template.backends.django.DjangoTemplates',
        'DIRS': [BASE_DIR / 'templates'],
        'APP_DIRS': True,
        'OPTIONS': {
            'context_processors': [
                'django.template.context_processors.request',
                'django.contrib.auth.context_processors.auth',
                'django.contrib.messages.context_processors.messages',
                'core.context_processors.roles',
            ],
        },
    },
]

WSGI_APPLICATION = 'atelier.wsgi.application'


# SQLite remains available as a one-time source for importing existing local
# records. Set ATELIER_USE_SUPABASE_DATABASE=1 to serve the web from Supabase.
_sqlite_database = {
    'ENGINE': 'django.db.backends.sqlite3',
    'NAME': BASE_DIR / 'db.sqlite3',
}
_supabase_database = {
    'ENGINE': 'django.db.backends.postgresql',
    'NAME': os.environ.get('SUPABASE_DB_NAME', 'postgres'),
    'USER': os.environ.get('SUPABASE_DB_USER', 'postgres.nyhnchmjptviwvdxgror'),
    'PASSWORD': os.environ.get('SUPABASE_DB_PASSWORD', ''),
    'HOST': os.environ.get('SUPABASE_DB_HOST', 'aws-0-sa-east-1.pooler.supabase.com'),
    'PORT': os.environ.get('SUPABASE_DB_PORT', '5432'),
    'OPTIONS': {'sslmode': 'require', 'connect_timeout': 10},
    'CONN_MAX_AGE': 0,
}
DATABASES = {
    'default': _supabase_database if (
        os.environ.get('ATELIER_USE_SUPABASE_DATABASE') == '1'
        or bool(os.environ.get('SUPABASE_DB_PASSWORD'))
    ) else _sqlite_database,
    'local_sqlite': _sqlite_database,
    'supabase': _supabase_database,
}


# Password validation
# https://docs.djangoproject.com/en/5.2/ref/settings/#auth-password-validators

AUTH_PASSWORD_VALIDATORS = [
    {
        'NAME': 'django.contrib.auth.password_validation.UserAttributeSimilarityValidator',
    },
    {
        'NAME': 'django.contrib.auth.password_validation.MinimumLengthValidator',
    },
    {
        'NAME': 'django.contrib.auth.password_validation.CommonPasswordValidator',
    },
    {
        'NAME': 'django.contrib.auth.password_validation.NumericPasswordValidator',
    },
]


# Internationalization
# https://docs.djangoproject.com/en/5.2/topics/i18n/

LANGUAGE_CODE = 'es-ec'

TIME_ZONE = 'America/Guayaquil'

USE_I18N = True

USE_TZ = True


# Static files (CSS, JavaScript, Images)
# https://docs.djangoproject.com/en/5.2/howto/static-files/

STATIC_URL = 'static/'
STATICFILES_DIRS = [BASE_DIR / 'static']
STATIC_ROOT = BASE_DIR / 'staticfiles'
STATICFILES_STORAGE = 'whitenoise.storage.CompressedManifestStaticFilesStorage'

# Archivos multimedia (imágenes de productos, propuestas, etc.)
MEDIA_URL = 'media/'
MEDIA_ROOT = BASE_DIR / 'media'

# Default primary key field type
# https://docs.djangoproject.com/en/5.2/ref/settings/#default-auto-field

DEFAULT_AUTO_FIELD = 'django.db.models.BigAutoField'


# Autenticación y redirecciones

LOGIN_URL = 'cuentas:acceder'
LOGIN_REDIRECT_URL = 'core:inicio'
LOGOUT_REDIRECT_URL = 'core:inicio'


# Mensajes (framework de Django)

MESSAGE_TAGS = {
    'debug': 'debug',
    'info': 'info',
    'success': 'success',
    'warning': 'warning',
    'error': 'error',
}


# Asistente de diseño con IA
# --------------------------
# 'demo':  Asistente de demostración (no genera imágenes reales).
#          Las propuestas son simuladas y así se indican en la interfaz.
# Para conectar un modelo real (p. ej. Qwen-Image) en el futuro, crear un
# proveedor en disenador/servicios y cambiar este valor.
AI_PROVEEDOR = os.environ.get('ATELIER_AI_PROVEEDOR', 'backend')
AI_URL_BASE = os.environ.get('ATELIER_AI_URL_BASE', '')

# Puente de chat de IA (API Spring Boot de Atelier).
AI_BACKEND_URL = os.environ.get('ATELIER_BACKEND_URL', 'http://localhost:8080')
AI_BACKEND_USER = os.environ.get('ATELIER_BACKEND_USER', os.environ.get('API_USER', 'atelier'))
AI_BACKEND_PASSWORD = os.environ.get('ATELIER_BACKEND_PASSWORD', os.environ.get('API_PASSWORD', 'atelier-dev'))
AI_BACKEND_TIMEOUT = int(os.environ.get('ATELIER_BACKEND_TIMEOUT', '90'))
AI_BACKEND_IMAGE_TIMEOUT = int(os.environ.get('ATELIER_BACKEND_IMAGE_TIMEOUT', '330'))

# API de negocio del backend Spring. La web llama este servicio desde Django;
# sus credenciales nunca se envían al navegador.
API_BASE_URL = AI_BACKEND_URL.rstrip('/') + '/api/v1'
API_USER = AI_BACKEND_USER
API_PASSWORD = AI_BACKEND_PASSWORD
API_TIMEOUT = AI_BACKEND_TIMEOUT

# Supabase Storage para imágenes persistentes compartidas entre dispositivos.
SUPABASE_URL = os.environ.get('SUPABASE_URL', 'https://nyhnchmjptviwvdxgror.supabase.co').rstrip('/')
SUPABASE_STORAGE_BUCKET = os.environ.get('SUPABASE_STORAGE_BUCKET', 'atelier-media')
SUPABASE_SERVICE_ROLE_KEY = os.environ.get('SUPABASE_SERVICE_ROLE_KEY', '')
