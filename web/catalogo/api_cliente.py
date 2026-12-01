"""Cliente HTTP de la API del backend de ATELIER.

La web no guarda datos de negocio: prendas y materiales viven en PostgreSQL y
los expone Spring Boot. Este módulo es el único punto de la web que habla con
esa API.

Las respuestas se convierten a objetos con la misma interfaz que usaban las
plantillas (``producto.categoria``, ``producto.get_absolute_url``,
``material.cantidad``, etc.) para no tener que reescribir todo el HTML.
"""

from __future__ import annotations

from dataclasses import dataclass
from types import SimpleNamespace
from typing import Any

import requests
from django.conf import settings
from django.urls import reverse
from django.utils.text import slugify


class ApiNoDisponible(RuntimeError):
    """La API no respondió o devolvió un error.

    Las vistas la capturan para mostrar un aviso en lugar de un error 500.
    """


# --- Adaptadores ---------------------------------------------------------


@dataclass(frozen=True)
class Prenda:
    """Una prenda de la API con la interfaz que esperan las plantillas."""

    id: int
    nombre: str
    slug: str
    tipo: str
    estilo: str
    colores: str
    tela: str
    descripcion: str
    estado: str

    # Estados del ciclo de vida que devuelve el backend.
    ESTADOS = {
        'BORRADOR': 'Borrador',
        'GENERANDO': 'En generación',
        'GENERADA': 'Generada',
        'ANALIZADA': 'Analizada',
    }

    @property
    def pk(self) -> int:
        return self.id

    @property
    def categoria(self) -> SimpleNamespace:
        """La API no tiene categorías: se usa el tipo de prenda."""
        tipo = (self.tipo or 'prenda').strip()
        return SimpleNamespace(nombre=tipo.capitalize(), slug=slugify(tipo))

    def get_tipo_display(self) -> str:
        return (self.tipo or 'Prenda').capitalize()

    def get_estado_display(self) -> str:
        return self.ESTADOS.get((self.estado or '').upper(), self.estado or '—')

    # Campos que la plantilla muestra y que la API no expone todavía.
    @property
    def color(self) -> str:
        return self.colores

    @property
    def composicion(self) -> str:
        return self.tela

    @property
    def precio(self) -> None:
        return None

    @property
    def unidades(self) -> None:
        return None

    @property
    def imagen(self) -> None:
        return None

    @property
    def estado_visual(self) -> None:
        """Insignia del catálogo (tendencia/nuevo/agotado).

        La API todavía no expone stock ni destacados, así que no se inventa
        una etiqueta.
        """
        return None

    @property
    def temporada(self) -> str:
        return ''

    def get_temporada_display(self) -> str:
        return '—'

    def get_absolute_url(self) -> str:
        return reverse('catalogo:detalle', kwargs={'slug': self.slug})

    @classmethod
    def desde_api(cls, datos: dict[str, Any]) -> 'Prenda':
        return cls(
            id=datos.get('id'),
            nombre=datos.get('nombre') or '',
            slug=datos.get('slug') or '',
            tipo=datos.get('tipoPrenda') or '',
            estilo=datos.get('estilo') or '',
            colores=datos.get('colores') or '',
            tela=datos.get('tela') or '',
            descripcion=datos.get('descripcion') or '',
            estado=datos.get('estado') or '',
        )


@dataclass(frozen=True)
class Material:
    """Un material del inventario con la interfaz que espera la plantilla."""

    id: int
    nombre: str
    tipo: str = ''
    color: str = ''
    unidad: str = ''
    stock: float = 0.0
    stock_minimo: float = 0.0
    estado: str = ''
    proveedor: str = ''
    precio_unitario: float = 0.0
    activo: bool = True
    actualizado: str = ''
    slug: str = ''
    composicion_textil: str = ''
    acabado: str = ''
    ubicacion: str = ''

    UNIDADES = {
        'METRO': 'Metro',
        'UNIDAD': 'Unidad',
        'KILOGRAMO': 'Kilogramo',
        'ROLLO': 'Rollo',
    }

    @property
    def categoria(self) -> str:
        return self.tipo or 'Sin categoría'

    @property
    def pk(self) -> int | None:
        """Alias compatible con los modelos Django para las plantillas admin."""
        return self.id

    @property
    def tipo_tela(self) -> str:
        return self.tipo

    @property
    def composicion(self) -> str:
        return self.composicion_textil

    @property
    def cantidad(self) -> float:
        return self.stock

    def get_unidad_medida_display(self) -> str:
        return self.UNIDADES.get((self.unidad or '').upper(), self.unidad or '')

    def get_estado_display(self) -> str:
        return {'AGOTADO': 'Agotado', 'BAJO': 'Stock bajo', 'DISPONIBLE': 'Disponible'}.get(
            (self.estado or '').upper(), self.estado or '—'
        )

    @property
    def agotado(self) -> bool:
        return (self.estado or '').upper() == 'AGOTADO'

    @property
    def stock_bajo(self) -> bool:
        return (self.estado or '').upper() == 'BAJO'

    @property
    def disponible(self) -> bool:
        return (self.estado or '').upper() == 'DISPONIBLE'

    @classmethod
    def desde_api(cls, datos: dict[str, Any]) -> 'Material':
        return cls(
            id=datos.get('id'),
            nombre=datos.get('nombre') or '',
            tipo=datos.get('tipo') or '',
            color=datos.get('color') or '',
            unidad=datos.get('unidad') or '',
            stock=_numero(datos.get('stock')),
            stock_minimo=_numero(datos.get('stockMinimo')),
            estado=datos.get('estado') or '',
            proveedor=datos.get('proveedor') or '',
            precio_unitario=_numero(datos.get('precioUnitario')),
            activo=bool(datos.get('activo', True)),
            actualizado=datos.get('actualizadoEn') or '',
            slug=datos.get('slug') or '',
            composicion_textil=datos.get('composicion') or '',
            acabado=datos.get('tipoTela') or '',
            ubicacion=datos.get('ubicacion') or '',
        )


@dataclass(frozen=True)
class TendenciaCatalogo:
    """Tendencia mantenida en Supabase con los campos de la plantilla web."""

    id: int
    nombre: str
    descripcion: str
    tipo: str
    temporada: str
    color: str
    popularidad: int
    imagen: Any
    activa: bool = True
    region: str = ''
    fuente: str = ''
    url_origen: str = ''
    estilo: str = ''
    tela: str = ''
    slug: str = ''
    orden: int = 0

    @property
    def pk(self) -> int | None:
        """Alias compatible con los modelos Django para las plantillas admin."""
        return self.id

    def get_tipo_display(self) -> str:
        return {'COLOR': 'Color', 'TELA': 'Tela', 'ESTILO': 'Estilo',
                'PRENDA': 'Prenda', 'TEMPORADA': 'Temporada'}.get(self.tipo, self.tipo)

    @classmethod
    def desde_api(cls, datos: dict[str, Any]) -> 'TendenciaCatalogo':
        valores = [datos.get('estilo'), datos.get('tela'), datos.get('colores')]
        valores = [str(valor).strip() for valor in valores if valor and str(valor).strip()]
        url_imagen = (datos.get('imagenUrl') or '').strip()
        if url_imagen:
            from .storage_supabase import url_publica
            url_imagen = url_publica(url_imagen)
        return cls(
            id=datos.get('id'),
            nombre=datos.get('titulo') or 'Tendencia textil',
            descripcion=' · '.join(valores) or 'Inspiración textil de ATELIER.',
            tipo='ESTILO' if datos.get('estilo') else ('TELA' if datos.get('tela') else 'COLOR'),
            temporada=datos.get('temporada') or '',
            color=datos.get('color') or '',
            popularidad=int(datos.get('popularidad') or 0),
            imagen=SimpleNamespace(url=url_imagen, name=datos.get('imagenUrl') or '') if url_imagen else None,
            activa=bool(datos.get('activa', True)),
            region=datos.get('region') or '',
            fuente=datos.get('fuente') or '',
            url_origen=datos.get('urlOrigen') or '',
            estilo=datos.get('estilo') or '',
            tela=datos.get('tela') or '',
            slug=datos.get('slug') or '',
            orden=int(datos.get('orden') or 0),
        )


@dataclass(frozen=True)
class CategoriaCatalogo:
    id: int
    nombre: str
    slug: str
    descripcion: str = ''
    orden: int = 0

    @property
    def pk(self) -> int | None:
        """Alias compatible con los modelos Django para las plantillas admin."""
        return self.id

    @classmethod
    def desde_api(cls, datos: dict[str, Any]) -> 'CategoriaCatalogo':
        return cls(
            id=datos.get('id'),
            nombre=datos.get('nombre') or '',
            slug=datos.get('slug') or '',
            descripcion=datos.get('descripcion') or '',
            orden=int(datos.get('orden') or 0),
        )


@dataclass(frozen=True)
class ProductoCatalogo:
    """Producto comercial de Supabase, expuesto por la API Spring."""

    id: int
    nombre: str
    slug: str
    descripcion: str
    tipo: str
    categoria: SimpleNamespace
    estilo: str
    temporada: str
    color: str
    composicion: str
    precio: float
    unidades: int
    imagen: Any
    es_destacado: bool
    es_tendencia: bool
    es_nuevo: bool

    @property
    def pk(self) -> int:
        return self.id

    @property
    def colores(self) -> str:
        return self.color

    @property
    def tela(self) -> str:
        return self.composicion

    @property
    def disponible(self) -> bool:
        return self.unidades > 0

    @property
    def estado(self) -> str | None:
        if not self.disponible:
            return 'agotado'
        if self.es_tendencia:
            return 'tendencia'
        if self.es_nuevo:
            return 'nuevo'
        return None

    @property
    def estado_visual(self) -> str | None:
        return self.estado

    def get_tipo_display(self) -> str:
        return {'PRENDA': 'Prenda', 'TELA': 'Tela', 'ACCESORIO': 'Accesorio'}.get(
            self.tipo.upper(), self.tipo
        )

    def get_estado_display(self) -> str:
        return {'agotado': 'Agotado', 'tendencia': 'Tendencia', 'nuevo': 'Nuevo'}.get(
            self.estado or '', 'Disponible'
        )

    def get_temporada_display(self) -> str:
        return {'PV': 'Primavera-Verano', 'OI': 'Otoño-Invierno', 'AT': 'Atemporal'}.get(
            self.temporada, self.temporada
        )

    def get_absolute_url(self) -> str:
        return reverse('catalogo:detalle', kwargs={'slug': self.slug})

    @classmethod
    def desde_api(cls, datos: dict[str, Any]) -> 'ProductoCatalogo':
        categoria = datos.get('categoria') or {}
        ruta_imagen = (datos.get('imagen') or '').strip()
        imagen = None
        if ruta_imagen:
            from .storage_supabase import url_publica
            url_imagen = url_publica(ruta_imagen)
            imagen = SimpleNamespace(url=url_imagen, name=ruta_imagen)
        return cls(
            id=datos.get('id'),
            nombre=datos.get('nombre') or '',
            slug=datos.get('slug') or '',
            descripcion=datos.get('descripcion') or '',
            tipo=datos.get('tipo') or '',
            categoria=SimpleNamespace(
                id=categoria.get('id'),
                nombre=categoria.get('nombre') or '',
                slug=categoria.get('slug') or '',
            ),
            estilo=datos.get('estilo') or '',
            temporada=datos.get('temporada') or 'AT',
            color=datos.get('color') or '',
            composicion=datos.get('composicion') or '',
            precio=_numero(datos.get('precio')),
            unidades=int(datos.get('unidades') or 0),
            imagen=imagen,
            es_destacado=bool(datos.get('esDestacado', False)),
            es_tendencia=bool(datos.get('esTendencia', False)),
            es_nuevo=bool(datos.get('esNuevo', False)),
        )


@dataclass(frozen=True)
class Paginador:
    """Mínimo de ``django.core.paginator.Paginator`` que usan las plantillas."""

    count: int
    num_pages: int

    @property
    def page_range(self) -> range:
        return range(1, self.num_pages + 1)


@dataclass(frozen=True)
class Pagina:
    """Mínimo de ``django.core.paginator.Page`` que usan las plantillas."""

    object_list: list
    number: int
    tamano: int
    paginator: Paginador
    primera: bool
    ultima: bool

    def has_other_pages(self) -> bool:
        return self.paginator.num_pages > 1

    def has_previous(self) -> bool:
        return not self.primera

    def has_next(self) -> bool:
        return not self.ultima

    def previous_page_number(self) -> int:
        return self.number - 1

    def next_page_number(self) -> int:
        return self.number + 1

    @classmethod
    def vacia(cls) -> 'Pagina':
        return cls([], 1, 0, Paginador(0, 1), True, True)


# --- Llamadas a la API ---------------------------------------------------


def _numero(valor: Any) -> float:
    try:
        return float(valor)
    except (TypeError, ValueError):
        return 0.0


def _url(path: str) -> str:
    return '%s/%s' % (settings.API_BASE_URL.rstrip('/'), path.lstrip('/'))


def _get(path: str, params: dict[str, Any] | None = None) -> Any:
    """GET autenticado. Devuelve ``None`` si el recurso no existe (404)."""
    try:
        respuesta = requests.get(
            _url(path),
            params=params,
            auth=(settings.API_USER, settings.API_PASSWORD),
            timeout=settings.API_TIMEOUT,
        )
    except requests.RequestException as exc:
        raise ApiNoDisponible(
            'No se pudo conectar con la API (%s).' % settings.API_BASE_URL
        ) from exc

    if respuesta.status_code == 404:
        return None
    if respuesta.status_code >= 400:
        raise ApiNoDisponible(
            'La API respondió %s al pedir %s.' % (respuesta.status_code, path)
        )

    try:
        return respuesta.json()
    except ValueError as exc:
        raise ApiNoDisponible('La API devolvió una respuesta que no es JSON.') from exc


def _parametros(**filtros: Any) -> dict[str, Any]:
    return {clave: valor for clave, valor in filtros.items() if valor not in (None, '')}


def _escribir(
    metodo: str, path: str, cuerpo: dict[str, Any] | None = None,
    params: dict[str, Any] | None = None,
) -> Any:
    try:
        respuesta = requests.request(
            metodo,
            _url(path),
            json=cuerpo,
            params=params,
            auth=(settings.API_USER, settings.API_PASSWORD),
            timeout=settings.API_TIMEOUT,
        )
    except requests.RequestException as exc:
        raise ApiNoDisponible(
            'No se pudo conectar con la API (%s).' % settings.API_BASE_URL
        ) from exc
    if respuesta.status_code >= 400:
        detalle = ''
        try:
            error_api = respuesta.json()
            if isinstance(error_api, dict):
                detalle = str(error_api.get('mensaje') or '')
                campos = error_api.get('campos')
                if isinstance(campos, dict) and campos:
                    detalle += ' Campos: ' + ', '.join(
                        '%s (%s)' % (nombre, motivo)
                        for nombre, motivo in campos.items()
                    )
        except ValueError:
            pass
        sufijo = (' ' + detalle) if detalle else ''
        raise ApiNoDisponible(
            'La API respondió %s al guardar %s.%s' % (
                respuesta.status_code, path, sufijo,
            )
        )
    if respuesta.status_code == 204 or not respuesta.content:
        return None
    try:
        return respuesta.json()
    except ValueError as exc:
        raise ApiNoDisponible('La API devolvió una respuesta que no es JSON.') from exc


def listar_categorias_catalogo() -> list[CategoriaCatalogo]:
    datos = _get('catalogo/categorias') or []
    return [CategoriaCatalogo.desde_api(item) for item in datos]


def crear_categoria_catalogo(cuerpo: dict[str, Any]) -> CategoriaCatalogo:
    datos = _escribir('POST', 'catalogo/categorias', cuerpo)
    return CategoriaCatalogo.desde_api(datos)


def actualizar_categoria_catalogo(pk: int, cuerpo: dict[str, Any]) -> CategoriaCatalogo:
    return CategoriaCatalogo.desde_api(_escribir('PUT', 'catalogo/categorias/%s' % pk, cuerpo))


def eliminar_categoria_catalogo(pk: int) -> None:
    _escribir('DELETE', 'catalogo/categorias/%s' % pk)


def listar_productos_catalogo(
    pagina: int = 1,
    tamano: int = 12,
    q: str | None = None,
    categoria: str | None = None,
    tipo: str | None = None,
    temporada: str | None = None,
    estilo: str | None = None,
) -> Pagina:
    datos = _get(
        'catalogo/productos',
        _parametros(
            pagina=pagina, tamano=tamano, q=q, categoria=categoria, tipo=tipo,
            temporada=temporada, estilo=estilo,
        ),
    ) or {'items': []}
    items = [ProductoCatalogo.desde_api(item) for item in datos.get('items', [])]
    return Pagina(
        object_list=items,
        number=int(datos.get('pagina', pagina)),
        tamano=int(datos.get('tamano', tamano)),
        paginator=Paginador(
            count=int(datos.get('total', len(items))),
            num_pages=int(datos.get('totalPaginas', 1)),
        ),
        primera=bool(datos.get('primera', True)),
        ultima=bool(datos.get('ultima', True)),
    )


def producto_catalogo_por_slug(slug: str) -> ProductoCatalogo | None:
    datos = _get('catalogo/productos/slug/%s' % slug)
    return ProductoCatalogo.desde_api(datos) if datos else None


def producto_catalogo_por_id(pk: int) -> ProductoCatalogo | None:
    datos = _get('catalogo/productos/%s' % pk)
    return ProductoCatalogo.desde_api(datos) if datos else None


def crear_producto_catalogo(cuerpo: dict[str, Any]) -> ProductoCatalogo:
    return ProductoCatalogo.desde_api(_escribir('POST', 'catalogo/productos', cuerpo))


def actualizar_producto_catalogo(pk: int, cuerpo: dict[str, Any]) -> ProductoCatalogo:
    return ProductoCatalogo.desde_api(
        _escribir('PUT', 'catalogo/productos/%s' % pk, cuerpo)
    )


def eliminar_producto_catalogo(pk: int) -> None:
    _escribir('DELETE', 'catalogo/productos/%s' % pk)


def crear_material(cuerpo: dict[str, Any]) -> Material:
    return Material.desde_api(_escribir('POST', 'materiales', cuerpo))


def actualizar_material(pk: int, cuerpo: dict[str, Any]) -> Material:
    return Material.desde_api(_escribir('PUT', 'materiales/%s' % pk, cuerpo))


def eliminar_material(pk: int) -> None:
    _escribir('DELETE', 'materiales/%s' % pk)


def crear_tendencia(cuerpo: dict[str, Any]) -> TendenciaCatalogo:
    return TendenciaCatalogo.desde_api(_escribir('POST', 'tendencias', cuerpo))


def actualizar_tendencia(pk: int, cuerpo: dict[str, Any]) -> TendenciaCatalogo:
    return TendenciaCatalogo.desde_api(_escribir('PUT', 'tendencias/%s' % pk, cuerpo))


def eliminar_tendencia(pk: int) -> None:
    _escribir('DELETE', 'tendencias/%s' % pk)


def listar_prendas(
    pagina: int = 1,
    tamano: int = 12,
    q: str | None = None,
    tipo: str | None = None,
    estilo: str | None = None,
    estado: str | None = None,
) -> Pagina:
    """Lista paginada de prendas, con los filtros que acepta la API."""
    datos = _get(
        'prendas',
        _parametros(pagina=pagina, tamano=tamano, q=q, tipo=tipo, estilo=estilo, estado=estado),
    ) or {'items': []}

    items = [Prenda.desde_api(item) for item in datos.get('items', [])]
    return Pagina(
        object_list=items,
        number=int(datos.get('pagina', pagina)),
        tamano=int(datos.get('tamano', tamano)),
        paginator=Paginador(
            count=int(datos.get('total', len(items))),
            num_pages=int(datos.get('totalPaginas', 1)),
        ),
        primera=bool(datos.get('primera', True)),
        ultima=bool(datos.get('ultima', True)),
    )


def obtener_por_slug(slug: str) -> Prenda | None:
    """Detalle de una prenda. ``None`` si el slug no existe (404)."""
    datos = _get('prendas/slug/%s' % slug)
    return Prenda.desde_api(datos) if datos else None


def opciones_catalogo() -> tuple[list[str], list[str]]:
    """Tipos y estilos distintos para los filtros del catálogo."""
    pagina = listar_prendas(pagina=1, tamano=100)
    tipos = sorted({p.tipo for p in pagina.object_list if p.tipo})
    estilos = sorted({p.estilo for p in pagina.object_list if p.estilo})
    return tipos, estilos


def total_prendas() -> int:
    """Total de prendas, para los informes."""
    return listar_prendas(tamano=1).paginator.count


def listar_materiales(q: str | None = None, estado: str | None = None) -> list[Material]:
    """Inventario completo (la API devuelve todo si no se pagina)."""
    estados = {'disponible': 'DISPONIBLE', 'bajo': 'BAJO', 'agotado': 'AGOTADO'}
    estado_api = estados.get((estado or '').strip().lower(), estado)
    datos = _get('materiales', _parametros(q=q, estado=estado_api)) or {'items': []}
    return [Material.desde_api(item) for item in datos.get('items', [])]


def listar_tendencias(solo_activas: bool = False) -> list[TendenciaCatalogo]:
    """Obtiene todas las tendencias públicas desde la API conectada a Supabase."""
    datos = _get('tendencias') or {'items': []}
    tendencias = [TendenciaCatalogo.desde_api(item) for item in datos.get('items', [])]
    return [t for t in tendencias if t.activa] if solo_activas else tendencias


def listar_datos_web(recurso: str, propietario: str | None = None) -> list[dict[str, Any]]:
    """Lee datos privados del usuario persistidos por Spring en Supabase."""
    datos = _get('web/%s' % recurso, _parametros(propietario=propietario)) or []
    return datos


def comprobar_api_datos_web() -> None:
    """Confirma que Spring ejecuta la ruta de datos y que Supabase ya migró V7."""
    try:
        respuesta = requests.get(
            _url('web/auditoria'), params={'propietario': '__verificacion__'},
            auth=(settings.API_USER, settings.API_PASSWORD), timeout=settings.API_TIMEOUT,
        )
    except requests.RequestException as exc:
        raise ApiNoDisponible('No se pudo conectar con la API Spring.') from exc
    if respuesta.status_code == 404:
        raise ApiNoDisponible('Spring aún no tiene activa la API web de Supabase (migración V7).')
    if respuesta.status_code >= 400:
        raise ApiNoDisponible('Spring respondió %s al revisar la migración V7.' % respuesta.status_code)


def obtener_dato_web(recurso: str, propietario: str, clave: str) -> dict[str, Any] | None:
    """Obtiene un registro privado sin consultar tablas de negocio Django."""
    return _get(
        'web/%s/%s' % (recurso, clave), {'propietario': propietario}
    )


def guardar_dato_web(
    recurso: str, propietario: str, clave: str, datos: dict[str, Any]
) -> dict[str, Any]:
    """Crea o actualiza un registro privado mediante la API de Spring."""
    resultado = _escribir(
        'PUT', 'web/%s/%s' % (recurso, clave), datos,
        params={'propietario': propietario},
    )
    return resultado.get('datos', datos)


def registrar_actividad_agente(agente: str, estado: str, usuario: str | None = None) -> None:
    """Guarda en Supabase una notificación de ejecución del asistente."""
    from datetime import datetime, timezone
    from uuid import uuid4

    guardar_dato_web('actividad_agente', usuario or 'visitante', uuid4().hex, {
        'agente': agente,
        'estado': estado,
        'usuario': usuario,
        'creada': datetime.now(timezone.utc).isoformat(),
    })


def eliminar_dato_web(recurso: str, propietario: str, clave: str) -> None:
    """Elimina un registro privado del propietario autenticado."""
    # _escribir soporta parámetros en la ruta; para evitar mezclar propietarios
    # se ejecuta aquí la llamada con la query explícita.
    try:
        respuesta = requests.delete(
            _url('web/%s/%s' % (recurso, clave)),
            params={'propietario': propietario},
            auth=(settings.API_USER, settings.API_PASSWORD),
            timeout=settings.API_TIMEOUT,
        )
    except requests.RequestException as exc:
        raise ApiNoDisponible(
            'No se pudo conectar con la API (%s).' % settings.API_BASE_URL
        ) from exc
    if respuesta.status_code >= 400:
        raise ApiNoDisponible(
            'La API respondió %s al eliminar un registro.' % respuesta.status_code
        )
