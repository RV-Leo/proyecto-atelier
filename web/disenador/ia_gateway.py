"""Cliente HTTP del puente de conversación con IA de Spring Boot."""

import base64
import ipaddress
import json
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from urllib.parse import urljoin, urlparse

from django.conf import settings


class PuenteIAError(Exception):
    """Error legible al comunicarse con el backend o el proveedor de IA."""


def _origen_http(url):
    """Normaliza el origen HTTP, incluyendo el puerto predeterminado."""
    partes = urlparse(url)
    esquema = partes.scheme.lower()
    if esquema not in {'http', 'https'} or not partes.hostname:
        return None
    try:
        puerto = partes.port or (443 if esquema == 'https' else 80)
    except ValueError:
        return None
    return esquema, partes.hostname.rstrip('.').lower(), puerto


def _es_loopback(host):
    if host == 'localhost':
        return True
    try:
        return ipaddress.ip_address(host).is_loopback
    except ValueError:
        return False


def _es_storage_supabase(url):
    """Acepta URLs de objetos en Storage, incluso si el proyecto usa otro host."""
    partes = urlparse(url)
    host = (partes.hostname or '').rstrip('.').lower()
    # La ruta evita permitir que una URL arbitraria de Supabase se use como
    # destino de descarga. Supabase sirve los objetos bajo este prefijo.
    ruta_storage = partes.path.startswith('/storage/v1/object/')
    host_supabase = host.endswith('.supabase.co') or host.endswith('.supabase.in')
    return partes.scheme.lower() == 'https' and host_supabase and ruta_storage


def solicitar_backend(ruta, metodo='POST', cuerpo=None, bytes_respuesta=False, timeout=None):
    """Llama a una ruta del backend Atelier con la autenticación local configurada."""
    url_base = settings.AI_BACKEND_URL.rstrip('/')
    if not url_base:
        raise PuenteIAError('Configura ATELIER_BACKEND_URL para conectar Atelier IA.')

    datos = json.dumps(cuerpo).encode('utf-8') if cuerpo is not None else None
    cabeceras = {'Accept': 'image/*,*/*' if bytes_respuesta else 'application/json'}
    if datos is not None:
        cabeceras['Content-Type'] = 'application/json'
    usuario = settings.AI_BACKEND_USER
    clave = settings.AI_BACKEND_PASSWORD
    if usuario and clave:
        token = base64.b64encode(f'{usuario}:{clave}'.encode('utf-8')).decode('ascii')
        cabeceras['Authorization'] = f'Basic {token}'

    solicitud = Request(
        urljoin(url_base + '/', ruta.lstrip('/')),
        data=datos,
        headers=cabeceras,
        method=metodo,
    )
    try:
        with urlopen(solicitud, timeout=timeout or settings.AI_BACKEND_TIMEOUT) as respuesta_http:
            contenido = respuesta_http.read()
    except HTTPError as error:
        try:
            detalle = json.loads(error.read().decode('utf-8'))
        except (UnicodeDecodeError, json.JSONDecodeError):
            detalle = None
        mensaje = detalle.get('mensaje') if isinstance(detalle, dict) else None
        if isinstance(mensaje, str) and mensaje.strip():
            raise PuenteIAError(mensaje.strip()) from error
        if error.code in (401, 403):
            raise PuenteIAError(
                'El backend rechazó el acceso. Revisa las credenciales de la API.'
            ) from error
        if error.code == 503:
            raise PuenteIAError(
                'El backend está activo, pero falta configurar el proveedor de IA o no está disponible.'
            ) from error
        raise PuenteIAError(
            f'El backend respondió con el estado {error.code} al procesar la solicitud.'
        ) from error
    except (URLError, TimeoutError) as error:
        raise PuenteIAError(
            'No se pudo conectar con el backend de IA en '
            f'{settings.AI_BACKEND_URL}. Inícialo y revisa su configuración.'
        ) from error

    if bytes_respuesta:
        return contenido
    try:
        return json.loads(contenido.decode('utf-8'))
    except (UnicodeDecodeError, json.JSONDecodeError) as error:
        raise PuenteIAError('El backend de IA devolvió una respuesta no válida.') from error


def descargar_imagen_backend(ruta):
    """Descarga una imagen del mismo backend que devolvió su ruta."""
    url_base = settings.AI_BACKEND_URL.rstrip('/')
    if not isinstance(ruta, str) or not ruta.strip():
        raise PuenteIAError('El backend no devolvió una dirección de imagen válida.')
    ruta = ruta.strip()
    origen_base = _origen_http(url_base)
    if origen_base is None:
        raise PuenteIAError('La dirección base del backend no es una URL HTTP válida.')
    # Las rutas relativas de Spring deben resolverse desde la raíz del host,
    # aunque ATELIER_BACKEND_URL incluya un prefijo como /api/v1.
    url = urljoin(f'{origen_base[0]}://{origen_base[1]}:{origen_base[2]}/', ruta)
    origen_imagen = urlparse(url)
    # La imagen puede vivir en el propio backend (modo disco) o en Supabase
    # Storage (modo compartido). Ambos orígenes son válidos.
    origenes_permitidos = {origen_base}
    supabase_url = getattr(settings, 'SUPABASE_URL', '')
    origen_supabase = None
    if supabase_url:
        origen_supabase = _origen_http(supabase_url)
        if origen_supabase:
            origenes_permitidos.add(origen_supabase)
    origen_imagen_normalizado = _origen_http(url)
    es_storage_supabase = _es_storage_supabase(url)
    es_alias_local_backend = (
        origen_imagen_normalizado is not None
        and origen_imagen_normalizado[0] == origen_base[0]
        and origen_imagen_normalizado[2] == origen_base[2]
        and _es_loopback(origen_imagen_normalizado[1])
        and _es_loopback(origen_base[1])
    )
    if (origen_imagen_normalizado not in origenes_permitidos
            and not es_alias_local_backend and not es_storage_supabase):
        host_rechazado = origen_imagen.hostname if origen_imagen.hostname else 'desconocido'
        raise PuenteIAError(
            'El backend devolvió una dirección de imagen no válida '
            f'(origen: {origen_imagen.scheme}://{host_rechazado}).'
        )
    # Supabase Storage es público: se descarga sin la autenticación del backend.
    if es_storage_supabase or (
            origen_supabase is not None and origen_imagen_normalizado == origen_supabase):
        try:
            with urlopen(url, timeout=getattr(settings, 'AI_BACKEND_IMAGE_TIMEOUT', 240)) as respuesta:
                return respuesta.read()
        except (HTTPError, URLError, TimeoutError) as error:
            raise PuenteIAError('No se pudo descargar la imagen generada.') from error
    return solicitar_backend(url, metodo='GET', bytes_respuesta=True)


class ClientePuenteIA:
    """Envía el historial del chat al endpoint común de Atelier."""

    def conversar(self, mensajes, contexto=''):
        resultado = self.conversar_con_detalle(mensajes, contexto)
        return resultado['respuesta']

    def conversar_con_detalle(self, mensajes, contexto=''):
        """Devuelve la respuesta y metadatos del agente seleccionado en Spring."""
        respuesta = solicitar_backend(
            '/api/v1/ia/chat', cuerpo={'messages': mensajes, 'contexto': contexto}
        )
        texto = respuesta.get('respuesta') if isinstance(respuesta, dict) else None
        if not isinstance(texto, str) or not texto.strip():
            raise PuenteIAError('El backend de IA no devolvió una respuesta de texto.')
        return {
            'respuesta': texto.strip(),
            'agente': respuesta.get('agente') or 'ATELIER IA',
            'estado': respuesta.get('estado') or 'completado',
        }

    def editar_imagen(self, prompt, imagen_base64, content_type='image/png'):
        respuesta = solicitar_backend(
            '/api/v1/ia/images/edits',
            cuerpo={'prompt': prompt, 'imageBase64': imagen_base64, 'contentType': content_type},
            timeout=getattr(settings, 'AI_BACKEND_IMAGE_TIMEOUT', 240),
        )
        ruta = respuesta.get('imagenUrl') if isinstance(respuesta, dict) else None
        if not ruta:
            raise PuenteIAError('El backend no devolvió la imagen editada.')
        return descargar_imagen_backend(ruta), ruta
