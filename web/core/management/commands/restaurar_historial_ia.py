"""Compara un historial Markdown con Spring/Supabase; escribe solo con --aplicar.

La simulación es el modo predeterminado. Los registros equivalentes se conservan
sin cambiar sus fechas ni sobrescribir el historial ya guardado.
"""

import json
import re
import unicodedata
from pathlib import Path

from django.conf import settings
from django.core.management.base import BaseCommand, CommandError

from catalogo import api_cliente


def _normalizar(texto):
    texto = unicodedata.normalize('NFKD', str(texto or '').lower())
    return ''.join(c for c in texto if not unicodedata.combining(c)).strip()


def _equivalentes(actual, esperado):
    actual = _normalizar(actual)
    esperado = _normalizar(esperado)
    patron = ''.join('.' if c == '\ufffd' else re.escape(c) for c in actual)
    return bool(re.fullmatch(patron, esperado, flags=re.DOTALL))


def _id(fila):
    datos = fila.get('datos', {})
    try:
        return int(fila.get('clave'))
    except (TypeError, ValueError):
        try:
            return int(datos.get('django_id'))
        except (TypeError, ValueError):
            return None


def _conversacion_id_mensaje(datos):
    valor = str(datos.get('conversacion_id', ''))
    return valor[7:] if valor.startswith('legado-') else valor


class Command(BaseCommand):
    help = 'Restaura de forma segura el historial de IA documentado a Spring/Supabase.'

    def add_arguments(self, parser):
        parser.add_argument('archivo', help='Ruta del historial-ia.md exportado.')
        parser.add_argument(
            '--aplicar', action='store_true',
            help='Añade solo las conversaciones, mensajes y diseños que no existan.',
        )

    def handle(self, *args, **options):
        ruta = Path(options['archivo']).expanduser().resolve()
        if not ruta.is_file():
            raise CommandError(f'No se encontró el archivo: {ruta}')
        try:
            markdown = ruta.read_text(encoding='utf-8')
            bloque = re.search(r'## 4\..*?```json\s*(.*?)\s*```', markdown, re.DOTALL)
            if not bloque:
                raise ValueError('No se encontró la sección de datos JSON.')
            exportacion = json.loads(bloque.group(1))
        except (UnicodeError, ValueError, json.JSONDecodeError) as exc:
            raise CommandError(f'El historial no contiene JSON UTF-8 válido: {exc}') from exc

        try:
            api_cliente.comprobar_api_datos_web()
            existentes = {
                recurso: api_cliente.listar_datos_web(recurso)
                for recurso in ('conversacion', 'mensaje', 'diseno')
            }
        except api_cliente.ApiNoDisponible as exc:
            raise CommandError(f'No está disponible la API Spring/Supabase: {exc}') from exc

        # Los IDs se asignan por propietario para evitar colisiones con datos
        # existentes que usan los mismos IDs locales para otra conversación.
        siguientes = {}
        for recurso, filas in existentes.items():
            for fila in filas:
                owner = fila.get('propietario')
                siguiente = siguientes.setdefault((recurso, owner), 1)
                siguientes[(recurso, owner)] = max(siguiente, (_id(fila) or 0) + 1)

        def nuevo_id(recurso, owner):
            clave = (recurso, owner)
            valor = siguientes.get(clave, 1)
            siguientes[clave] = valor + 1
            return valor

        aplicar = options['aplicar']
        mensajes_doc = exportacion.get('mensajes', [])
        disenos_doc = exportacion.get('propuestas', [])
        importadas = {'conversacion': 0, 'mensaje': 0, 'diseno': 0}
        equivalentes = {'conversacion': 0, 'mensaje': 0, 'diseno': 0}
        imagenes_pendientes = 0

        mensajes_por_conv = {}
        for mensaje in mensajes_doc:
            mensajes_por_conv.setdefault(int(mensaje['conversacion_id']), []).append(mensaje)
        disenos_por_conv = {}
        for diseno in disenos_doc:
            disenos_por_conv.setdefault(int(diseno['conversacion_id']), []).append(diseno)

        for origen in sorted(exportacion.get('conversaciones', []), key=lambda c: int(c['id'])):
            origen_id = int(origen['id'])
            owner = origen['usuario']
            source_msgs = sorted(mensajes_por_conv.get(origen_id, []), key=lambda m: int(m['id']))
            candidatos = [f for f in existentes['conversacion']
                          if f.get('propietario') == owner
                          and _equivalentes(f.get('datos', {}).get('titulo'), origen.get('titulo'))]
            encontrado = None
            for candidato in candidatos:
                cid = str(_id(candidato) or '')
                actuales = [f for f in existentes['mensaje']
                            if f.get('propietario') == owner
                            and _conversacion_id_mensaje(f.get('datos', {})) in {cid, f"legado-{cid}"}]
                actuales.sort(key=lambda f: (f.get('datos', {}).get('creada', ''), _id(f) or 0))
                if len(actuales) == len(source_msgs) and all(
                    a.get('datos', {}).get('rol') == s.get('rol')
                    and _equivalentes(a.get('datos', {}).get('texto'), s.get('texto'))
                    for a, s in zip(actuales, source_msgs)
                ):
                    encontrado = candidato
                    break

            stable_key = f"restaurado-md-v1-c{origen_id}"
            if encontrado:
                conv_id = _id(encontrado)
                equivalentes['conversacion'] += 1
                mensajes_actuales = [f for f in existentes['mensaje']
                                     if f.get('propietario') == owner
                                     and _conversacion_id_mensaje(f.get('datos', {})) == str(conv_id)]
                if not mensajes_actuales:
                    mensajes_actuales = [f for f in existentes['mensaje']
                                         if f.get('propietario') == owner
                                         and _conversacion_id_mensaje(f.get('datos', {})) == f'legado-{conv_id}']
                mensajes_actuales.sort(key=lambda f: (f.get('datos', {}).get('creada', ''), _id(f) or 0))
                equivalentes['mensaje'] += len(list(zip(mensajes_actuales, source_msgs)))
            else:
                conv_existente = next((f for f in existentes['conversacion']
                                       if f.get('propietario') == owner and f.get('clave') == stable_key), None)
                conv_id = _id(conv_existente) if conv_existente else nuevo_id('conversacion', owner)
                if not conv_existente:
                    datos_conv = {'titulo': origen.get('titulo', ''), 'creada': origen.get('creada'),
                                  'actualizada': origen.get('actualizada'), 'django_id': conv_id,
                                  'historial_origen': 'historial-ia.md', 'id_origen': origen_id}
                    if aplicar:
                        api_cliente.guardar_dato_web('conversacion', owner, stable_key, datos_conv)
                    importadas['conversacion'] += 1

                for fuente in source_msgs:
                    clave = f"restaurado-md-v1-m{int(fuente['id'])}"
                    actual = next((f for f in existentes['mensaje']
                                   if f.get('propietario') == owner and f.get('clave') == clave), None)
                    if actual:
                        continue
                    msg_id = nuevo_id('mensaje', owner)
                    datos_msg = {'conversacion_id': str(conv_id), 'rol': fuente['rol'],
                                 'texto': fuente['texto'], 'creada': fuente['creada'],
                                 'django_id': msg_id, 'historial_origen': 'historial-ia.md',
                                 'id_origen': int(fuente['id'])}
                    if aplicar:
                        api_cliente.guardar_dato_web('mensaje', owner, clave, datos_msg)
                    importadas['mensaje'] += 1

            # Si la coincidencia fue una conversación preexistente, también
            # corrige sus diseños equivalentes; en caso contrario crea diseños
            # con IDs nuevos y estables. Las rutas sin archivo quedan pendientes.
            for fuente in disenos_por_conv.get(origen_id, []):
                clave = f"restaurado-md-v1-d{int(fuente['id'])}"
                disponibles = existentes['diseno']
                candidato = next((f for f in disponibles
                                  if f.get('propietario') == owner
                                  and str(f.get('datos', {}).get('conversacion_id')) in
                                      {str(conv_id), f'legado-{origen_id}'}
                                  and _equivalentes(f.get('datos', {}).get('prompt'), fuente.get('prompt'))
                                  and _equivalentes(f.get('datos', {}).get('resultado_resumen'), fuente.get('resultado_resumen'))), None)
                if candidato:
                    equivalentes['diseno'] += 1
                    continue
                else:
                    existente_clave = next((f for f in disponibles
                                            if f.get('propietario') == owner and f.get('clave') == clave), None)
                    if existente_clave:
                        continue
                    diseno_id = nuevo_id('diseno', owner)
                    clave_d = clave
                    datos_d = {}
                imagen_fuente = fuente.get('imagen') or ''
                ruta_imagen = settings.MEDIA_ROOT / imagen_fuente if imagen_fuente else None
                imagen_guardada = imagen_fuente if ruta_imagen and ruta_imagen.is_file() else ''
                if imagen_fuente and not imagen_guardada:
                    imagenes_pendientes += 1
                datos_d.update({
                    'django_id': diseno_id, 'conversacion_id': conv_id,
                    'prompt': fuente.get('prompt', ''), 'tipo_prenda': fuente.get('tipo_prenda', ''),
                    'estilo': fuente.get('estilo', ''), 'temporada': fuente.get('temporada', ''),
                    'calidad': fuente.get('calidad', ''), 'paleta': fuente.get('paleta', ''),
                    'resultado_resumen': fuente.get('resultado_resumen', ''),
                    'imagen': imagen_guardada, 'imagen_pendiente': imagen_fuente if not imagen_guardada else '',
                    'es_favorita': bool(fuente.get('es_favorita', False)),
                    'es_demo': bool(fuente.get('es_demo', False)), 'creada': fuente.get('creada'),
                    'historial_origen': 'historial-ia.md', 'id_origen': int(fuente['id']),
                })
                if aplicar:
                    api_cliente.guardar_dato_web('diseno', owner, clave_d, datos_d)
                if not candidato:
                    importadas['diseno'] += 1

        modo = 'Importación aplicada' if aplicar else 'Simulación; no se escribió nada'
        resumen = ', '.join(f'{k}: {v}' for k, v in importadas.items())
        resumen += '; coincidencias conservadas ' + ', '.join(f'{k}: {v}' for k, v in equivalentes.items())
        resumen += f'; imágenes sin archivo local: {imagenes_pendientes}'
        if not aplicar:
            resumen += '; para importar solo las filas nuevas, volver a ejecutar con --aplicar'
        self.stdout.write(self.style.SUCCESS(f'{modo}: {resumen}'))
