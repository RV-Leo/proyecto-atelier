"""Registro de cambios realizados mediante las pantallas administrativas ATELIER."""

import json
from datetime import datetime, timezone
from types import SimpleNamespace
from uuid import uuid4

from django.core.serializers.json import DjangoJSONEncoder

from catalogo import api_cliente
from .models import EventoAuditoria


CAMPOS_SENSIBLES = {'password', 'password1', 'password2', 'token', 'secret', 'api_key'}


def _valor_campo(objeto, nombre):
    """Obtiene un valor seguro y serializable, sin leer campos secretos."""
    if nombre.lower() in CAMPOS_SENSIBLES:
        return None
    if nombre == 'groups' and hasattr(objeto, 'groups'):
        return list(objeto.groups.order_by('name').values_list('name', flat=True))

    try:
        campo = objeto._meta.get_field(nombre)
    except Exception:
        return None
    if not getattr(campo, 'concrete', False):
        return None

    valor = getattr(objeto, campo.attname)
    if valor is None or isinstance(valor, (str, int, float, bool)):
        return valor
    return str(valor)


def _valor_serializable(valor):
    if valor is None or isinstance(valor, (str, int, float, bool, list, dict, tuple)):
        return json.loads(json.dumps(valor, cls=DjangoJSONEncoder))
    if hasattr(valor, 'pk'):
        return str(valor)
    if hasattr(valor, 'all'):
        return list(valor.values_list('name', flat=True))
    if hasattr(valor, 'name'):
        return valor.name
    return json.loads(json.dumps(valor, cls=DjangoJSONEncoder))


def _cambios(request, objeto, accion, formulario=None):
    if formulario is not None:
        nombres = formulario.changed_data
        antes = formulario.initial
        despues = formulario.cleaned_data
    elif accion == EventoAuditoria.Accion.ELIMINAR:
        nombres = [campo.name for campo in objeto._meta.concrete_fields]
        antes, despues = {}, {}
    else:
        nombres = [campo.name for campo in objeto._meta.concrete_fields]
        antes, despues = {}, {}

    cambios = []
    for nombre in nombres:
        if nombre.lower() in CAMPOS_SENSIBLES:
            continue
        etiqueta = nombre
        try:
            etiqueta = str(objeto._meta.get_field(nombre).verbose_name)
        except Exception:
            if nombre != 'groups':
                continue

        valor_actual = (
            despues.get(nombre) if formulario is not None
            else _valor_campo(objeto, nombre)
        )
        valor_anterior = antes.get(nombre) if formulario is not None else None

        if accion == EventoAuditoria.Accion.ELIMINAR:
            valor_anterior, valor_actual = valor_actual, None

        valor_anterior = _valor_serializable(valor_anterior)
        valor_actual = _valor_serializable(valor_actual)

        cambios.append({
            'campo': etiqueta,
            'antes': valor_anterior,
            'despues': valor_actual,
        })
    return cambios


def registrar_cambio(request, objeto, accion, formulario=None):
    """Persiste la auditoría en Supabase a través de la API Spring."""
    actor = request.user if request.user.is_authenticated else None
    registro = {
        'actor': actor.get_username() if actor else 'Sistema',
        'accion': accion,
        'aplicacion': objeto._meta.app_label,
        'modelo': str(objeto._meta.verbose_name),
        'objeto_id': str(objeto.pk),
        'objeto': str(objeto)[:240],
        'cambios': _cambios(request, objeto, accion, formulario),
        'ip': request.META.get('REMOTE_ADDR'),
        'creada': datetime.now(timezone.utc).isoformat(),
    }
    api_cliente.guardar_dato_web(
        'auditoria', 'administracion',
        uuid4().hex, registro,
    )
    return SimpleNamespace(**registro)
