"""Vistas del catálogo de ATELIER: listado, búsqueda, filtros y detalle."""

from django.contrib.auth.decorators import login_required
from django.shortcuts import render

from . import api_cliente
from .services import CatalogoService

servicio_catalogo = CatalogoService()


def lista(request):
    """Catálogo con búsqueda por nombre/descripción y filtros."""
    context = servicio_catalogo.lista(
        {clave: request.GET.get(clave, '').strip() for clave in
         ('q', 'categoria', 'tipo', 'temporada', 'estilo')},
        request.GET.get('pagina'),
    )
    if request.user.is_authenticated:
        from cuentas.repositories import CuentasRepository
        context['url_catalogo_actual'] = request.get_full_path()
        context['mostrar_accion_coleccion'] = True
        try:
            context['colecciones_usuario'] = CuentasRepository().colecciones_usuario(request.user)
        except api_cliente.ApiNoDisponible:
            context['colecciones_usuario'] = []
            context['error_colecciones'] = True
    return render(request, 'catalogo/lista.html', context)


def detalle(request, slug):
    """Detalle de un producto con relacionados y estado de favorito."""
    try:
        context = servicio_catalogo.detalle(slug, request.user)
    except api_cliente.ApiNoDisponible as exc:
        return render(
            request,
            'catalogo/detalle.html',
            {'error_api': str(exc)},
            status=503,
        )
    if request.user.is_authenticated:
        from cuentas.repositories import CuentasRepository
        context['url_catalogo_actual'] = request.get_full_path()
        context['mostrar_accion_coleccion'] = True
        try:
            context['colecciones_usuario'] = CuentasRepository().colecciones_usuario(request.user)
        except api_cliente.ApiNoDisponible:
            context['colecciones_usuario'] = []
            context['error_colecciones'] = True
    return render(request, 'catalogo/detalle.html', context)


@login_required
def inventario(request):
    """Inventario de materiales y telas con estado del stock."""
    context = servicio_catalogo.inventario({
        'estado': request.GET.get('estado', '').strip(),
        'q': request.GET.get('q', '').strip(),
    })
    return render(request, 'catalogo/inventario.html', context)
