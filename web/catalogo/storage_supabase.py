"""Carga de imágenes al bucket público de Supabase Storage desde el servidor Django."""

from pathlib import PurePosixPath
from urllib.parse import quote
from uuid import uuid4
from functools import lru_cache
from pathlib import Path

import requests
from django.conf import settings

from .api_cliente import ApiNoDisponible


def _headers(clave, content_type=None):
    """Autentica claves actuales sb_secret solo con apikey; las service_role antiguas son JWT."""
    clave = str(clave or '').strip()
    es_secreta_actual = clave.startswith('sb_secret_')
    es_jwt_legacy = clave.startswith('eyJ')
    if not es_secreta_actual and not es_jwt_legacy:
        raise ApiNoDisponible(
            'La clave de Storage no tiene un formato válido. Usa la clave Supabase '
            'sb_secret_... o el JWT antiguo service_role (eyJ...). No uses la clave de Pollinations.'
        )
    headers = {'apikey': clave}
    if es_jwt_legacy:
        headers['Authorization'] = 'Bearer ' + clave
    if content_type:
        headers['Content-Type'] = content_type
    return headers


def url_publica(ruta):
    if not ruta:
        return ''
    if str(ruta).startswith(('https://', 'http://', '/')):
        return str(ruta)
    local = Path(settings.MEDIA_ROOT) / str(ruta)
    if local.is_file():
        return settings.MEDIA_URL.rstrip('/') + '/' + str(ruta).lstrip('/')
    base = (getattr(settings, 'SUPABASE_URL', '') or '').rstrip('/')
    if base:
        bucket = quote(settings.SUPABASE_STORAGE_BUCKET, safe='')
        objeto = quote(str(ruta).lstrip('/'), safe='/')
        return f'{base}/storage/v1/object/public/{bucket}/{objeto}'
    return settings.MEDIA_URL.rstrip('/') + '/' + str(ruta).lstrip('/')


@lru_cache(maxsize=4)
def _asegurar_bucket(base, bucket, clave):
    headers = _headers(clave)
    try:
        actual = requests.get(f'{base}/storage/v1/bucket/{quote(bucket, safe="")}',
                              headers=headers, timeout=20)
        if actual.status_code == 200:
            return
        bucket_ausente = actual.status_code == 404 or (
            actual.status_code == 400 and 'NoSuchBucket' in actual.text
        )
        if not bucket_ausente:
            actual.raise_for_status()
        creado = requests.post(f'{base}/storage/v1/bucket', headers={**headers, 'Content-Type': 'application/json'},
            json={'id': bucket, 'name': bucket, 'public': True, 'file_size_limit': 10485760,
                  'allowed_mime_types': ['image/jpeg', 'image/png', 'image/webp', 'image/avif', 'image/gif']}, timeout=20)
        if creado.status_code >= 400:
            raise ApiNoDisponible('No se pudo preparar el bucket público %s en Supabase Storage.' % bucket)
    except requests.RequestException as exc:
        respuesta = getattr(exc, 'response', None)
        estado = ' HTTP %s.' % respuesta.status_code if respuesta is not None else ''
        detalle = ' '.join(respuesta.text.split())[:180] if respuesta is not None else ''
        raise ApiNoDisponible(
            'No se pudo comprobar el bucket de Supabase Storage.%s %s' % (estado, detalle)
        ) from exc


def subir_imagen(archivo, carpeta, nombre_original=None, ruta_objeto=None):
    """Sube un archivo validado por Django a un bucket público de imágenes."""
    base = (getattr(settings, 'SUPABASE_URL', '') or '').rstrip('/')
    clave = getattr(settings, 'SUPABASE_SERVICE_ROLE_KEY', '')
    if not base or not clave:
        raise ApiNoDisponible(
            'Para subir imágenes configura SUPABASE_URL y SUPABASE_SERVICE_ROLE_KEY en web/.env.'
        )
    content_type = getattr(archivo, 'content_type', '')
    if not content_type:
        extension_original = PurePosixPath(nombre_original or getattr(archivo, 'name', '')).suffix.lower()
        content_type = {'.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.png': 'image/png',
                        '.webp': 'image/webp', '.avif': 'image/avif', '.gif': 'image/gif'}.get(extension_original, 'image/png')
    if not content_type.startswith('image/'):
        raise ApiNoDisponible('El archivo seleccionado no es una imagen válida.')
    extension = PurePosixPath(nombre_original or getattr(archivo, 'name', 'imagen')).suffix.lower()
    if extension not in {'.jpg', '.jpeg', '.png', '.webp', '.avif', '.gif'}:
        extension = '.jpg' if content_type in ('image/jpeg', 'image/jpg') else '.png'
    ruta = ruta_objeto or ('%s/%s%s' % (carpeta.strip('/'), uuid4().hex, extension))
    bucket = quote(settings.SUPABASE_STORAGE_BUCKET, safe='')
    objeto = quote(ruta, safe='/')
    headers = {**_headers(clave, content_type), 'x-upsert': 'true' if ruta_objeto else 'false'}
    _asegurar_bucket(base, settings.SUPABASE_STORAGE_BUCKET, clave)
    endpoint = f'{base}/storage/v1/object/{bucket}/{objeto}'
    try:
        respuesta = requests.post(endpoint, headers=headers, data=archivo, timeout=45)
    except requests.RequestException as exc:
        raise ApiNoDisponible('No se pudo conectar con Supabase Storage.') from exc
    if respuesta.status_code >= 400:
        detalle = ' '.join(respuesta.text.split())[:240]
        raise ApiNoDisponible(
            'Supabase Storage rechazó la imagen (%s). Revisa el bucket público %s y sus permisos. %s'
            % (respuesta.status_code, settings.SUPABASE_STORAGE_BUCKET, detalle)
        )
    return url_publica(ruta)
