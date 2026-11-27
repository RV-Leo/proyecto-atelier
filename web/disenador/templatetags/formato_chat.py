"""Filtros de presentación seguros para las respuestas del chat."""

import re

from django import template
from django.utils.html import escape
from django.utils.safestring import mark_safe


register = template.Library()

_ITEM_LISTA = re.compile(r'^\s*[-*•]\s+(.+)$')
_NEGRITA = re.compile(r'\*\*(.+?)\*\*')
_CURSIVA = re.compile(r'(?<!\*)\*(?!\*)(.+?)(?<!\*)\*(?!\*)')
_CODIGO = re.compile(r'`([^`]+)`')


def _formatear_en_linea(texto):
    """Convierte énfasis limitado después de escapar todo el contenido."""
    seguro = str(escape(texto))
    seguro = _CODIGO.sub(r'<code>\1</code>', seguro)
    seguro = _NEGRITA.sub(r'<strong>\1</strong>', seguro)
    return _CURSIVA.sub(r'<em>\1</em>', seguro)


@register.filter
def formato_chat(valor):
    """Muestra párrafos, listas y énfasis sin aceptar HTML del modelo."""
    lineas = str(valor or '').replace('\r\n', '\n').replace('\r', '\n').split('\n')
    bloques = []
    parrafo = []
    lista = []

    def cerrar_parrafo():
        if parrafo:
            contenido = ' '.join(parrafo)
            bloques.append('<p>%s</p>' % _formatear_en_linea(contenido))
            parrafo.clear()

    def cerrar_lista():
        if lista:
            items = ''.join('<li>%s</li>' % _formatear_en_linea(item) for item in lista)
            bloques.append('<ul>%s</ul>' % items)
            lista.clear()

    for linea in lineas:
        texto = linea.strip()
        if not texto:
            cerrar_parrafo()
            cerrar_lista()
            continue

        elemento = _ITEM_LISTA.match(linea)
        if elemento:
            cerrar_parrafo()
            lista.append(elemento.group(1).strip())
        else:
            cerrar_lista()
            parrafo.append(texto)

    cerrar_parrafo()
    cerrar_lista()
    return mark_safe(''.join(bloques))
