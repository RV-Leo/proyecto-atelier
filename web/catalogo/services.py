"""Casos de uso del catálogo e inventario."""

from django.http import Http404

from .repositories import CatalogoRepository
from . import api_cliente
from .api_cliente import Pagina, Paginador


class CatalogoService:
    """Aplica filtros y prepara los datos que consume la interfaz."""

    def __init__(self, repository=None):
        self.repository = repository or CatalogoRepository()

    def lista(self, filtros, numero_pagina, por_pagina=12):
        categoria = filtros.get('categoria', '')
        try:
            numero_pagina = max(int(numero_pagina or 1), 1)
        except (TypeError, ValueError):
            numero_pagina = 1
        error_api = ''
        try:
            categorias = api_cliente.listar_categorias_catalogo()
        except api_cliente.ApiNoDisponible as exc:
            categorias = []
            error_api = str(exc)
        categoria_activa = next((c for c in categorias if c.slug == categoria), None)
        try:
            pagina = api_cliente.listar_productos_catalogo(
                pagina=numero_pagina or 1,
                tamano=por_pagina,
                q=filtros.get('q'),
                categoria=categoria,
                tipo=filtros.get('tipo'),
                temporada=filtros.get('temporada'),
                estilo=filtros.get('estilo'),
            )
        except api_cliente.ApiNoDisponible as exc:
            pagina = Pagina([], 1, por_pagina, Paginador(0, 1), True, True)
            error_api = error_api or str(exc)
        inicio = (pagina.number - 1) * por_pagina + 1
        fin = min(pagina.number * por_pagina, pagina.paginator.count)
        resumen = (
            {'inicio': inicio, 'fin': fin, 'total': pagina.paginator.count}
            if pagina.has_other_pages() else None
        )
        try:
            pagina_estilos = api_cliente.listar_productos_catalogo(pagina=1, tamano=100)
        except api_cliente.ApiNoDisponible as exc:
            pagina_estilos = Pagina([], 1, 100, Paginador(0, 1), True, True)
            error_api = error_api or str(exc)
        return {
            'pagina': pagina,
            'categorias': categorias,
            'categoria_activa': categoria_activa,
            'estilos': sorted({p.estilo for p in pagina_estilos.object_list if p.estilo}),
            'filtros': {
                'q': filtros.get('q', ''),
                'tipo': filtros.get('tipo', ''),
                'temporada': filtros.get('temporada', ''),
                'estilo': filtros.get('estilo', ''),
                'categoria': categoria,
            },
            'resumen': resumen,
            'error_api': error_api,
        }

    def detalle(self, slug, usuario):
        producto = api_cliente.producto_catalogo_por_slug(slug)
        if producto is None:
            raise Http404('Producto no encontrado.')
        es_favorito = (
            self.repository.es_favorito(usuario, producto)
            if usuario.is_authenticated else False
        )
        pagina_relacionados = api_cliente.listar_productos_catalogo(
            pagina=1, tamano=5, categoria=producto.categoria.slug
        )
        return {
            'producto': producto,
            'relacionados': [
                p for p in pagina_relacionados.object_list if p.id != producto.id
            ][:4],
            'es_favorito': es_favorito,
            # La ficha solo ofrece guardar productos que tienen un ID válido
            # en el catálogo de Spring/Supabase.
            'favoritos_disponibles': bool(getattr(producto, 'pk', None)),
        }

    def inventario(self, filtros):
        try:
            todos = api_cliente.listar_materiales()
            error_api = ''
        except api_cliente.ApiNoDisponible as exc:
            todos = []
            error_api = str(exc)
        totales = {
            'disponible': sum(1 for m in todos if m.disponible),
            'bajo': sum(1 for m in todos if m.stock_bajo),
            'agotado': sum(1 for m in todos if m.agotado),
        }
        q = (filtros.get('q') or '').casefold()
        materiales = [m for m in todos if (
            not q or q in ' '.join((m.nombre, m.tipo, m.color, m.proveedor)).casefold()
        )]
        estado = (filtros.get('estado') or '').casefold()
        if estado == 'agotado':
            materiales = [m for m in materiales if m.agotado]
        elif estado == 'bajo':
            materiales = [m for m in materiales if m.stock_bajo]
        elif estado == 'disponible':
            materiales = [m for m in materiales if m.disponible and not m.stock_bajo]
        return {
            'materiales': materiales,
            'categorias': sorted({m.categoria for m in todos if m.categoria}),
            'estado_activo': filtros.get('estado', ''),
            'q': filtros.get('q', ''),
            'totales': totales,
            'total': len(materiales),
            'error_api': error_api,
        }
