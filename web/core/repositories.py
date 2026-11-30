"""Consultas de lectura para portada, informes y panel administrativo."""

from django.contrib.auth import get_user_model
from django.contrib.admin.models import ADDITION, CHANGE, DELETION, LogEntry
from types import SimpleNamespace
from datetime import datetime

from catalogo import api_cliente
from cuentas.repositories import CuentasRepository
from disenador.repositories import DisenadorRepository


class CoreRepository:
    """Agrupa consultas de lectura que combinan varios módulos del dominio."""

    def datos_portada(self):
        try:
            categorias = api_cliente.listar_categorias_catalogo()
            pagina = api_cliente.listar_productos_catalogo(pagina=1, tamano=100)
            productos = pagina.object_list
            tendencias = api_cliente.listar_tendencias(solo_activas=True)
        except api_cliente.ApiNoDisponible:
            categorias, productos, tendencias = [], [], []
        try:
            colecciones = CuentasRepository().colecciones_recomendadas()
        except api_cliente.ApiNoDisponible:
            colecciones = []
        destacados = [p for p in productos if p.es_destacado][:8]
        nuevas = [p for p in productos if p.es_nuevo][:4]
        if not nuevas:
            nuevas = productos[:4]
        portada = next((p for p in destacados if p.imagen), destacados[0] if destacados else None)
        return {
            'categorias': categorias,
            'destacados': destacados,
            'tendencias_moda': tendencias[:6],
            'colecciones': colecciones,
            'nuevas': nuevas,
            'producto_portada': portada,
        }

    def datos_informes(self):
        error_api = ''
        try:
            materiales = api_cliente.listar_materiales()
            categorias_api = api_cliente.listar_categorias_catalogo()
            productos_pagina = api_cliente.listar_productos_catalogo(pagina=1, tamano=100)
            productos = productos_pagina.object_list
            tendencias = api_cliente.listar_tendencias(solo_activas=True)
            total_productos = productos_pagina.paginator.count
        except api_cliente.ApiNoDisponible as exc:
            materiales, categorias_api, productos, tendencias = [], [], [], []
            total_productos = 0
            error_api = str(exc)
        try:
            colecciones_total = len(CuentasRepository().colecciones_todas())
        except api_cliente.ApiNoDisponible:
            colecciones_total = 0
        totales_categoria = {}
        for producto in productos:
            slug = producto.categoria.slug
            totales_categoria[slug] = totales_categoria.get(slug, 0) + 1
        categorias = [SimpleNamespace(nombre=c.nombre, total=totales_categoria.get(c.slug, 0))
                      for c in categorias_api if totales_categoria.get(c.slug, 0)]
        try:
            total_propuestas = len(api_cliente.listar_datos_web('diseno'))
        except api_cliente.ApiNoDisponible:
            total_propuestas = 0
        return {
            'total_productos': total_productos,
            'total_tipos': len({p.tipo for p in productos}),
            'total_materiales': len(materiales),
            'total_tendencias': len(tendencias),
            'total_propuestas': total_propuestas,
            'total_colecciones': colecciones_total,
            'materiales': materiales,
            'stock_materiales': sum(m.stock for m in materiales),
            'agotados': sum(1 for m in materiales if m.agotado),
            'categorias': categorias,
            'stock_productos': sum(p.unidades for p in productos),
            'agotados_productos': sum(1 for p in productos if p.unidades == 0),
            'tendencias_top': tendencias[:6],
            'error_api': error_api,
        }

    def actividad_informes(self, limite=25):
        """Combina auditoría del panel propio y cambios del admin de Django."""
        datos_auditoria = api_cliente.listar_datos_web('auditoria')
        eventos = []
        for fila in datos_auditoria[:limite]:
            dato = fila.get('datos', {})
            fecha = dato.get('creada') or fila.get('creadoEn')
            if isinstance(fecha, str):
                fecha = datetime.fromisoformat(fecha.replace('Z', '+00:00'))
            eventos.append({
                'fecha': fecha,
                'actor': dato.get('actor') or 'Cuenta eliminada',
                'accion': {
                    'crear': 'Creación', 'actualizar': 'Actualización',
                    'eliminar': 'Eliminación',
                }.get(dato.get('accion'), dato.get('accion', 'Cambio')),
                'modulo': dato.get('modelo') or dato.get('aplicacion') or 'Registro',
                'registro': dato.get('objeto') or '',
                'origen': 'Panel ATELIER · Supabase',
                'cambios': dato.get('cambios') or [],
            })
        descripciones = {
            ADDITION: 'Creación',
            CHANGE: 'Actualización',
            DELETION: 'Eliminación',
        }
        registros_django = LogEntry.objects.select_related('user', 'content_type')[:limite]
        eventos.extend({
            'fecha': registro.action_time,
            'actor': registro.user.get_username() if registro.user_id else 'Cuenta eliminada',
            'accion': descripciones.get(registro.action_flag, 'Cambio'),
            'modulo': registro.content_type.name if registro.content_type_id else 'Registro',
            'registro': registro.object_repr,
            'origen': 'Administración Django',
            'cambios': [],
            'detalle': registro.get_change_message(),
        } for registro in registros_django)
        eventos.sort(key=lambda evento: evento['fecha'], reverse=True)

        datos_actividad = api_cliente.listar_datos_web('actividad_agente')[:limite]
        actividades_agentes = []
        for fila in datos_actividad:
            dato = fila.get('datos', {})
            fecha = dato.get('creada') or fila.get('creadoEn')
            if isinstance(fecha, str):
                fecha = datetime.fromisoformat(fecha.replace('Z', '+00:00'))
            nombre_usuario = dato.get('usuario')
            usuario = SimpleNamespace(get_username=lambda nombre=nombre_usuario: nombre) if nombre_usuario else None
            estado = dato.get('estado', 'completado')
            actividades_agentes.append(SimpleNamespace(
                agente=dato.get('agente', 'ATELIER IA'), estado=estado,
                creada=fecha, usuario=usuario,
                get_estado_display=lambda valor=estado: {
                    'completado': 'Atendida', 'fuera_dominio': 'Fuera del alcance',
                }.get(valor, valor),
            ))
        return {
            'historial_administrativo': eventos[:limite],
            'total_eventos_auditoria': len(datos_auditoria) + LogEntry.objects.count(),
            'actividad_agentes': actividades_agentes,
            'total_actividad_agentes': len(actividades_agentes),
        }

    def datos_panel(self):
        usuario = get_user_model()
        error_api = ''
        try:
            materiales = api_cliente.listar_materiales()
            categorias_api = api_cliente.listar_categorias_catalogo()
            pagina = api_cliente.listar_productos_catalogo(pagina=1, tamano=100)
            productos = pagina.object_list
            tendencias = api_cliente.listar_tendencias(solo_activas=True)
            total_productos = pagina.paginator.count
        except api_cliente.ApiNoDisponible as exc:
            materiales, categorias_api, productos, tendencias = [], [], [], []
            total_productos = 0
            error_api = str(exc)
        try:
            colecciones = CuentasRepository().colecciones_todas()
        except api_cliente.ApiNoDisponible:
            colecciones = []
        total_usuarios = usuario.objects.count()
        total_administradores = (
            usuario.objects.filter(groups__name='Administradores').distinct().count()
            + usuario.objects.filter(is_superuser=True).count()
        )
        try:
            propuestas = DisenadorRepository().propuestas_todas()
        except api_cliente.ApiNoDisponible:
            propuestas = []
        return {
            'materiales': materiales,
            'total_usuarios': total_usuarios,
            'total_administradores': total_administradores,
            'productos': total_productos,
            'categorias_total': len(categorias_api),
            'tendencias_activas': len(tendencias),
            'propuestas_total': len(propuestas),
            'colecciones_total': len(colecciones),
            'categorias': sorted([
                SimpleNamespace(nombre=c.nombre, total=sum(1 for p in productos if p.categoria.slug == c.slug))
                for c in categorias_api
            ], key=lambda c: (-c.total, c.nombre)),
            'productos_recientes': productos[:6],
            'tendencias': tendencias[:6],
            'propuestas_recientes': propuestas[:6],
            'colecciones_recientes': sorted(
                colecciones, key=lambda c: c.creada.timestamp() if c.creada else 0,
                reverse=True)[:6],
            'usuarios_recientes': usuario.objects.order_by('-date_joined')[:6],
            'stock_materiales': sum(m.stock for m in materiales),
            'error_api': error_api,
        }

    def usuarios(self):
        return get_user_model().objects.prefetch_related('groups').order_by('-date_joined')
