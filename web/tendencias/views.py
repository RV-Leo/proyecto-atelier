"""Vistas de tendencias textiles de ATELIER."""

from django.shortcuts import render

from catalogo.api_cliente import ApiNoDisponible

from .services import TendenciasService

servicio_tendencias = TendenciasService()


def lista(request):
    """Tendencias con filtros por tipo, temporada y búsqueda."""
    filtros = {clave: request.GET.get(clave, '').strip()
               for clave in ('q', 'tipo', 'temporada')}
    try:
        contexto = servicio_tendencias.lista(filtros)
    except ApiNoDisponible as exc:
        contexto = {'error_api': str(exc), 'tendencias': [], 'tipos': [],
                    'temporadas': [], 'filtros': filtros}
    return render(request, 'tendencias/lista.html', contexto)
