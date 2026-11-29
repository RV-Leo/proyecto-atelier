"""Vistas del catálogo de ATELIER: listado, búsqueda, filtros y detalle."""

from django.contrib.auth.decorators import login_required
from django.shortcuts import render

from .api_cliente import ApiNoDisponible
from .services import CatalogoService

servicio_catalogo = CatalogoService()


def _sin_api(plantilla, request, exc, **contexto):
    return render(request, plantilla, {'error_api': str(exc), **contexto})


def lista(request):
    """Catálogo con búsqueda y filtros, leído en vivo desde la API."""
    filtros = {clave: request.GET.get(clave, '').strip()
               for clave in ('q', 'categoria', 'tipo', 'temporada', 'estilo')}
    try:
        contexto = servicio_catalogo.lista(filtros, request.GET.get('pagina'))
    except ApiNoDisponible as exc:
        contexto = {'error_api': str(exc)}
    return render(request, 'catalogo/lista.html', contexto)


def detalle(request, slug):
    """Detalle de una prenda con relacionados y estado de favorito."""
    try:
        contexto = servicio_catalogo.detalle(slug, request.user)
    except ApiNoDisponible as exc:
        return _sin_api('catalogo/detalle.html', request, exc)
    return render(request, 'catalogo/detalle.html', contexto)


@login_required
def inventario(request):
    """Inventario de materiales y telas con estado del stock."""
    filtros = {
        'estado': request.GET.get('estado', '').strip(),
        'q': request.GET.get('q', '').strip(),
    }
    try:
        contexto = servicio_catalogo.inventario(filtros)
    except ApiNoDisponible as exc:
        return _sin_api('catalogo/inventario.html', request, exc)
    return render(request, 'catalogo/inventario.html', contexto)
