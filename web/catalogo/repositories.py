"""Acceso a datos del catálogo e inventario.

Django ya no guarda catálogo: todas las prendas y materiales se leen de la API
de Spring Boot, que es la única fuente de verdad (PostgreSQL en Supabase).
"""

from catalogo import api_cliente
from cuentas.models import Favorito


class CatalogoRepository:
    """Consultas del catálogo resueltas contra la API REST."""

    def listar(self, filtros, pagina, por_pagina):
        """Devuelve la página que ya trae la API (no hace falta Paginator local)."""
        # El filtro "categoría" de la web equivale al tipo real de la prenda.
        tipo = filtros.get('tipo') or filtros.get('categoria') or None
        return api_cliente.listar_prendas(
            pagina=pagina or 1,
            tamano=por_pagina,
            q=filtros.get('q') or None,
            tipo=tipo,
            estilo=filtros.get('estilo') or None,
        )

    def productos(self):
        return api_cliente.listar_todas_prendas()

    def producto_por_slug(self, slug):
        return api_cliente.obtener_por_slug(slug)

    def categorias(self):
        return api_cliente.categorias_catalogo()

    def categoria_por_slug(self, slug):
        return next((c for c in self.categorias() if c.slug == slug), None)

    def estilos(self):
        return api_cliente.opciones_catalogo()[1]

    def tipos(self):
        return api_cliente.opciones_catalogo()[0]

    def relacionados(self, producto, limite=4):
        return [p for p in self.productos()
                if p.slug != producto.slug and p.tipo == producto.tipo][:limite]

    def es_favorito(self, usuario, producto):
        if not usuario or not getattr(usuario, 'is_authenticated', False):
            return False
        return Favorito.objects.filter(usuario=usuario, producto_slug=producto.slug).exists()

    def materiales(self, filtros):
        return api_cliente.listar_materiales(
            q=filtros.get('q') or None,
            estado=filtros.get('estado') or None,
        )

    def categorias_materiales(self):
        return sorted({m.categoria for m in api_cliente.listar_materiales()})

    def totales_inventario(self):
        materiales = api_cliente.listar_materiales()
        return {
            'disponible': sum(1 for m in materiales if m.disponible),
            'bajo': sum(1 for m in materiales if m.stock_bajo and not m.agotado),
            'agotado': sum(1 for m in materiales if m.agotado),
        }

    def materiales_disponibles(self):
        return [m for m in api_cliente.listar_materiales() if m.disponible]

    def existen_materiales_agotados(self):
        return any(m.agotado for m in api_cliente.listar_materiales())
