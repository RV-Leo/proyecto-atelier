"""Casos de uso del catálogo e inventario (siempre sobre la API)."""

from django.http import Http404

from .repositories import CatalogoRepository


class CatalogoService:
    """Aplica filtros y prepara los datos que consume la interfaz."""

    def __init__(self, repository=None):
        self.repository = repository or CatalogoRepository()

    def lista(self, filtros, numero_pagina, por_pagina=12):
        pagina = self.repository.listar(filtros, numero_pagina, por_pagina)
        inicio = (pagina.number - 1) * por_pagina + 1
        fin = min(pagina.number * por_pagina, pagina.paginator.count)
        resumen = (
            {'inicio': inicio, 'fin': fin, 'total': pagina.paginator.count}
            if pagina.has_other_pages() else None
        )
        categoria = filtros.get('categoria', '')
        return {
            'pagina': pagina,
            'categorias': self.repository.categorias(),
            'categoria_activa': self.repository.categoria_por_slug(categoria) if categoria else None,
            'tipos': self.repository.tipos(),
            'estilos': self.repository.estilos(),
            'filtros': {
                'q': filtros.get('q', ''),
                'tipo': filtros.get('tipo', ''),
                'estilo': filtros.get('estilo', ''),
                'categoria': categoria,
            },
            'resumen': resumen,
        }

    def detalle(self, slug, usuario):
        producto = self.repository.producto_por_slug(slug)
        if producto is None:
            raise Http404('No existe la prenda %s' % slug)
        return {
            'producto': producto,
            'relacionados': self.repository.relacionados(producto),
            'es_favorito': self.repository.es_favorito(usuario, producto),
            'favoritos_disponibles': True,
        }

    def inventario(self, filtros):
        materiales = list(self.repository.materiales(filtros))
        return {
            'materiales': materiales,
            'categorias': self.repository.categorias_materiales(),
            'estado_activo': filtros.get('estado', ''),
            'q': filtros.get('q', ''),
            'totales': self.repository.totales_inventario(),
            'total': len(materiales),
        }
