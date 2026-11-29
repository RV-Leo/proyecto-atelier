"""Consultas de lectura para portada, informes y panel administrativo.

Los datos de negocio (prendas, materiales, tendencias) vienen de la API;
solo usuarios, colecciones y propuestas siguen en la base local de Django.
"""

from collections import Counter
from types import SimpleNamespace

from django.contrib.auth import get_user_model

from catalogo import api_cliente
from cuentas.models import Coleccion
from disenador.models import PropuestaDiseno


def _categorias_con_totales(prendas):
    conteo = Counter(p.tipo for p in prendas if p.tipo)
    return [SimpleNamespace(nombre=tipo.capitalize(), total=total)
            for tipo, total in conteo.items()]


class CoreRepository:
    """Agrupa consultas de lectura que combinan la API con datos locales."""

    def datos_portada(self):
        prendas = api_cliente.listar_todas_prendas()
        con_imagen = [p for p in prendas if p.imagen]
        return {
            'categorias': api_cliente.categorias_catalogo(),
            'destacados': con_imagen[:8],
            'tendencias_moda': api_cliente.listar_tendencias()[:6],
            'colecciones': Coleccion.objects.filter(es_recomendada=True)[:4],
            'nuevas': prendas[:4],
            'producto_portada': con_imagen[0] if con_imagen else None,
        }

    def datos_informes(self):
        materiales = api_cliente.listar_materiales()
        prendas = api_cliente.listar_todas_prendas()
        tendencias = api_cliente.listar_tendencias()
        return {
            'total_productos': len(prendas),
            'total_tipos': len({p.tipo for p in prendas if p.tipo}),
            'total_materiales': len(materiales),
            'total_tendencias': len(tendencias),
            'total_propuestas': PropuestaDiseno.objects.count(),
            'total_colecciones': Coleccion.objects.count(),
            'materiales': materiales,
            'stock_materiales': sum(float(m.cantidad) for m in materiales),
            'agotados': sum(1 for m in materiales if m.agotado),
            'categorias': _categorias_con_totales(prendas),
            'stock_productos': 0,
            'agotados_productos': 0,
            'tendencias_top': tendencias[:6],
        }

    def datos_panel(self):
        materiales = api_cliente.listar_materiales()
        prendas = api_cliente.listar_todas_prendas()
        tendencias = api_cliente.listar_tendencias()
        usuario = get_user_model()
        total_usuarios = usuario.objects.count()
        total_administradores = (
            usuario.objects.filter(groups__name='Administradores').distinct().count()
            + usuario.objects.filter(is_superuser=True).count()
        )
        return {
            'materiales': materiales,
            'total_usuarios': total_usuarios,
            'total_administradores': total_administradores,
            'productos': len(prendas),
            'categorias_total': len({p.tipo for p in prendas if p.tipo}),
            'tendencias_activas': len(tendencias),
            'propuestas_total': PropuestaDiseno.objects.count(),
            'colecciones_total': Coleccion.objects.count(),
            'categorias': _categorias_con_totales(prendas),
            'productos_recientes': prendas[:6],
            'tendencias': tendencias[:6],
            'propuestas_recientes': PropuestaDiseno.objects.select_related('usuario').order_by('-creada')[:6],
            'colecciones_recientes': Coleccion.objects.select_related('usuario').order_by('-creada')[:6],
            'usuarios_recientes': usuario.objects.order_by('-date_joined')[:6],
            'stock_materiales': sum(float(m.cantidad) for m in materiales),
        }

    def usuarios(self):
        return get_user_model().objects.prefetch_related('groups').order_by('-date_joined')
