"""Controladores HTTP del panel administrativo de ATELIER."""

from django.shortcuts import render

from catalogo.api_cliente import ApiNoDisponible

from .permisos import administrador_requerido
from .services import CoreService

servicio_core = CoreService()


@administrador_requerido
def inicio(request):
    """Muestra el panel con indicadores y registros recientes."""
    try:
        contexto = servicio_core.panel_administrativo()
    except ApiNoDisponible as exc:
        contexto = {'error_api': str(exc)}
    return render(request, 'panel/inicio.html', contexto)


@administrador_requerido
def usuarios(request):
    """Muestra las cuentas registradas y sus roles."""
    return render(request, 'panel/usuarios.html', servicio_core.usuarios_administrativos())
