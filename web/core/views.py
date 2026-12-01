"""Vistas de la aplicación core: inicio y estadísticas del proyecto."""

import csv

from django.http import HttpResponse
from django.shortcuts import redirect, render
from django.utils import timezone

from .permisos import administrador_requerido, es_administrador
from .services import CoreService

servicio_core = CoreService()


def _pagina_error(request, *, codigo, titulo, mensaje, sugerencia, status):
    """Renderiza una respuesta amable sin mostrar detalles internos."""
    return render(request, 'errores/error.html', {
        'codigo_error': codigo,
        'titulo_error': titulo,
        'mensaje_error': mensaje,
        'sugerencia_error': sugerencia,
    }, status=status)


def csrf_failure(request, reason=''):
    """Explica el 403 de CSRF sin revelar el diagnóstico técnico de Django."""
    return _pagina_error(
        request,
        codigo='403',
        titulo='No pudimos validar esta acción',
        mensaje=(
            'El formulario que enviaste ya no coincide con tu sesión actual. '
            'Esto suele pasar al dejar una página abierta, volver atrás o iniciar sesión en otra pestaña.'
        ),
        sugerencia='Vuelve a cargar la página e inténtalo otra vez. No se guardó ningún cambio.',
        status=403,
    )


def error_400(request, exception=None):
    return _pagina_error(request, codigo='400', titulo='La solicitud no es válida',
                         mensaje='No pudimos interpretar la acción que intentaste realizar.',
                         sugerencia='Vuelve a la página anterior y prueba de nuevo.', status=400)


def error_403(request, exception=None):
    return _pagina_error(request, codigo='403', titulo='No tienes acceso a esta acción',
                         mensaje='Tu cuenta no tiene permiso para ver o modificar este recurso.',
                         sugerencia='Inicia sesión con la cuenta adecuada o vuelve al inicio.', status=403)


def error_404(request, exception=None):
    return _pagina_error(request, codigo='404', titulo='Esta página no existe',
                         mensaje='La dirección puede haber cambiado o el contenido ya no está disponible.',
                         sugerencia='Puedes volver al inicio o explorar el catálogo.', status=404)


def error_500(request):
    return _pagina_error(request, codigo='500', titulo='Tuvimos un problema inesperado',
                         mensaje='No pudimos completar la operación en este momento.',
                         sugerencia='Inténtalo nuevamente en unos minutos. Si continúa, avisa al equipo.', status=500)


def inicio(request):
    """Portada pública de ATELIER.

    Cada estado de sesión recibe una experiencia distinta:

      · Visitante  -> portada pública de presentación.
      · Cliente    -> su dashboard privado (``cuentas:panel``).
      - Administrador: su panel administrativo (``panel:inicio``).
    """
    if es_administrador(request.user):
        return redirect('panel:inicio')
    if request.user.is_authenticated:
        return redirect('cuentas:panel')

    return render(request, 'core/inicio.html', servicio_core.portada())


@administrador_requerido
def informes(request):
    """Estadísticas reales del proyecto a partir de la base de datos."""
    return render(request, 'core/informes.html', servicio_core.informes())


@administrador_requerido
def descargar_informes(request):
    """Exporta los indicadores actuales como CSV compatible con hojas de cálculo."""
    datos = servicio_core.informes()
    respuesta = HttpResponse(content_type='text/csv; charset=utf-8')
    respuesta.write('\ufeff')
    respuesta['Content-Disposition'] = (
        f'attachment; filename="informe-atelier-{timezone.localdate():%Y%m%d}.csv"'
    )
    writer = csv.writer(respuesta)

    def escribir_fila(valores):
        celdas = []
        for valor in valores:
            if isinstance(valor, str) and valor.lstrip().startswith(('=', '+', '-', '@')):
                valor = "'" + valor
            celdas.append(valor)
        writer.writerow(celdas)

    escribir_fila(('Sección', 'Indicador', 'Valor'))

    resumen = (
        ('Catálogo', 'Productos registrados', datos['total_productos']),
        ('Catálogo', 'Tipos de producto', datos['total_tipos']),
        ('Inventario', 'Materiales registrados', datos['total_materiales']),
        ('Inventario', 'Existencia total de materiales', datos['stock_materiales']),
        ('Inventario', 'Materiales agotados', datos['agotados']),
        ('Inventario', 'Productos en existencia', datos['stock_productos']),
        ('Inventario', 'Productos agotados', datos['agotados_productos']),
        ('Tendencias', 'Tendencias activas', datos['total_tendencias']),
        ('Diseño', 'Propuestas generadas', datos['total_propuestas']),
        ('IA', 'Notificaciones de actividad de agentes', datos['total_actividad_agentes']),
        ('Auditoría', 'Cambios administrativos registrados', datos['total_eventos_auditoria']),
        ('Colecciones', 'Colecciones registradas', datos['total_colecciones']),
    )
    for fila in resumen:
        escribir_fila(fila)

    for categoria in datos['grafico_categorias']:
        escribir_fila(('Catálogo por categoría', categoria['nombre'], categoria['total']))
    for estado in datos['estados']:
        escribir_fila(('Estado del inventario', estado['etiqueta'], estado['total']))
    for tendencia in datos['tendencias_top']:
        escribir_fila(('Tendencias destacadas', tendencia.nombre, f'{tendencia.popularidad}%'))
    for actividad in datos['actividad_agentes']:
        escribir_fila((
            'Actividad de agentes', actividad.creada.strftime('%d/%m/%Y %H:%M'),
            f'{actividad.agente} · {actividad.get_estado_display()}'
            + (f' · {actividad.usuario.get_username()}' if actividad.usuario else ''),
        ))
    for evento in datos['historial_administrativo']:
        escribir_fila((
            'Auditoría administrativa', evento['fecha'].strftime('%d/%m/%Y %H:%M'),
            f"{evento['accion']} · {evento['registro']} · {evento['actor']} · {evento['origen']}",
        ))

    return respuesta
