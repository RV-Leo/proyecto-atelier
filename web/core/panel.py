"""Controladores HTTP del panel administrativo de ATELIER."""

from django.shortcuts import render

from .permisos import administrador_requerido
from .services import CoreService

servicio_core = CoreService()

AGENTES_PANEL = [
    {
        'nombre': 'Catálogo y precios',
        'especialidad': 'Productos, telas y precios vigentes',
        'consulta': (
            'Consulta en el catálogo y el inventario actuales de ATELIER los productos y telas '
            'disponibles, sus precios y existencias. Si no hay coincidencias, indícalo sin inventar datos.'
        ),
        'icono': 'precio',
    },
    {
        'nombre': 'Inventario y stock',
        'especialidad': 'Existencias, mínimos y alertas',
        'consulta': (
            'Revisa el inventario actual de ATELIER. Resume los materiales con su cantidad disponible, '
            'unidad, precio unitario, stock mínimo y estado; destaca los que tienen stock bajo o agotado.'
        ),
        'icono': 'inventario',
    },
    {
        'nombre': 'Viabilidad de producción',
        'especialidad': 'Materiales necesarios para confeccionar',
        'consulta': (
            'Ayúdame a evaluar la viabilidad de producir una prenda con el inventario actual de ATELIER. '
            'Consulta las existencias reales y pregúntame qué prenda y cantidades quiero fabricar antes '
            'de concluir si alcanza el material.'
        ),
        'icono': 'produccion',
    },
]


@administrador_requerido
def inicio(request):
    """Muestra el panel con indicadores y registros recientes."""
    contexto = servicio_core.panel_administrativo()
    contexto['agentes_panel'] = AGENTES_PANEL
    return render(request, 'panel/inicio.html', contexto)


@administrador_requerido
def usuarios(request):
    """Muestra las cuentas registradas y sus roles."""
    return render(request, 'panel/usuarios.html', servicio_core.usuarios_administrativos())
