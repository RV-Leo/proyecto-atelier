"""Dobles de la API REST para las pruebas de la web.

Todos los datos de negocio se leen de la API, así que los tests sustituyen las
funciones de ``catalogo.api_cliente`` en lugar de crear filas en SQLite.
"""

import math
from contextlib import contextmanager
from unittest.mock import patch

from .api_cliente import ApiNoDisponible, Material, Pagina, Paginador, Prenda, Tendencia


def prenda(id=1, nombre='Vestido de prueba', slug='vestido-de-prueba', tipo='vestido',
           estilo='boho', colores='crudo', tela='lino', descripcion='Prenda de prueba',
           estado='ANALIZADA', imagen_url='', creado_en=''):
    return Prenda(
        id=id, nombre=nombre, slug=slug, tipo=tipo, estilo=estilo, colores=colores,
        tela=tela, descripcion=descripcion, estado=estado, imagen_url=imagen_url,
        creado_en=creado_en,
    )


def pagina(items, numero=1, tamano=None, total_paginas=1):
    items = list(items)
    tamano = tamano if tamano is not None else max(len(items), 1)
    return Pagina(
        object_list=items,
        number=numero,
        tamano=tamano,
        paginator=Paginador(count=len(items), num_pages=total_paginas),
        primera=numero <= 1,
        ultima=numero >= total_paginas,
    )


def material(id=1, nombre='Lino', tipo='Telas', color='Natural', unidad='METRO',
             stock=40, stock_minimo=10, estado='DISPONIBLE', proveedor='Proveedor Andino',
             precio_unitario=12.5):
    return Material(
        id=id, nombre=nombre, tipo=tipo, color=color, unidad=unidad, stock=stock,
        stock_minimo=stock_minimo, estado=estado, proveedor=proveedor,
        precio_unitario=precio_unitario,
    )


def tendencia(id=1, titulo='Boho contemporáneo', region='Lima', fuente='PasarelaLocal',
              colores='terracota', estilo='boho', tela='lino'):
    return Tendencia(
        id=id, titulo=titulo, region=region, fuente=fuente, colores=colores,
        estilo=estilo, tela=tela,
    )


def _texto(prenda_item):
    return ' '.join((prenda_item.nombre, prenda_item.descripcion, prenda_item.tela,
                     prenda_item.colores, prenda_item.estilo, prenda_item.tipo)).lower()


@contextmanager
def api_simulada(prendas=None, materiales=None, tendencias=None):
    """Sustituye todas las lecturas de la API por listas en memoria."""
    prendas = list(prendas or [])
    materiales = list(materiales or [])
    tendencias = list(tendencias or [])

    def listar_prendas(pagina=1, tamano=12, q=None, tipo=None, estilo=None, estado=None):
        items = prendas
        if q:
            items = [p for p in items if str(q).lower() in _texto(p)]
        if tipo:
            items = [p for p in items if p.tipo == tipo]
        if estilo:
            items = [p for p in items if p.estilo == estilo]
        if estado:
            items = [p for p in items if p.estado == str(estado).upper()]
        tamanio = max(int(tamano or 12), 1)
        numero = max(int(pagina or 1), 1)
        total_paginas = max(math.ceil(len(items) / tamanio), 1)
        inicio = (numero - 1) * tamanio
        return Pagina(
            object_list=items[inicio:inicio + tamanio],
            number=numero,
            tamano=tamanio,
            paginator=Paginador(count=len(items), num_pages=total_paginas),
            primera=numero <= 1,
            ultima=numero >= total_paginas,
        )

    def obtener_por_slug(slug):
        return next((p for p in prendas if p.slug == slug), None)

    def listar_materiales(q=None, estado=None):
        items = materiales
        if q:
            items = [m for m in items
                     if str(q).lower() in ' '.join((m.nombre, m.tipo, m.color, m.proveedor)).lower()]
        if estado:
            items = [m for m in items if m.estado == str(estado).upper()]
        return list(items)

    def opciones():
        return (
            sorted({p.tipo for p in prendas if p.tipo}),
            sorted({p.estilo for p in prendas if p.estilo}),
        )

    def categorias():
        from django.utils.text import slugify
        tipos, _ = opciones()
        from types import SimpleNamespace
        return [SimpleNamespace(nombre=t.capitalize(), slug=slugify(t)) for t in tipos]

    with (
        patch('catalogo.api_cliente.listar_prendas', side_effect=listar_prendas),
        patch('catalogo.api_cliente.listar_todas_prendas', side_effect=lambda: list(prendas)),
        patch('catalogo.api_cliente.obtener_por_slug', side_effect=obtener_por_slug),
        patch('catalogo.api_cliente.listar_materiales', side_effect=listar_materiales),
        patch('catalogo.api_cliente.listar_tendencias', side_effect=lambda: list(tendencias)),
        patch('catalogo.api_cliente.opciones_catalogo', side_effect=opciones),
        patch('catalogo.api_cliente.categorias_catalogo', side_effect=categorias),
        patch('catalogo.api_cliente.total_prendas', side_effect=lambda: len(prendas)),
    ):
        yield


@contextmanager
def api_caida(mensaje='API caída'):
    """Simula un fallo de conexión con el backend."""
    def fallar(*args, **kwargs):
        raise ApiNoDisponible(mensaje)

    with (
        patch('catalogo.api_cliente.listar_prendas', side_effect=fallar),
        patch('catalogo.api_cliente.listar_todas_prendas', side_effect=fallar),
        patch('catalogo.api_cliente.obtener_por_slug', side_effect=fallar),
        patch('catalogo.api_cliente.listar_materiales', side_effect=fallar),
        patch('catalogo.api_cliente.listar_tendencias', side_effect=fallar),
        patch('catalogo.api_cliente.opciones_catalogo', side_effect=fallar),
        patch('catalogo.api_cliente.categorias_catalogo', side_effect=fallar),
    ):
        yield
