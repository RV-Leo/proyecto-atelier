"""Sube medios heredados a Supabase Storage y actualiza sus referencias remotas."""

from pathlib import Path
from io import BytesIO

import requests

from django.conf import settings
from django.core.management.base import BaseCommand, CommandError

from catalogo import api_cliente
from catalogo.storage_supabase import subir_imagen, url_publica


class Command(BaseCommand):
    help = 'Migra web/media a Supabase Storage y actualiza las referencias de Spring.'

    def handle(self, *args, **options):
        if not settings.SUPABASE_SERVICE_ROLE_KEY:
            self.stdout.write(self.style.WARNING(
                'SUPABASE_SERVICE_ROLE_KEY no está configurada. Se conservan los medios locales; '
                'configúrala en web/.env y vuelve a ejecutar este comando para compartir las imágenes.'
            ))
            return
        raiz = Path(settings.MEDIA_ROOT)
        if not raiz.exists():
            self.stdout.write(self.style.WARNING('No hay una carpeta web/media para migrar.'))
            return
        try:
            mapa = {}
            extensiones = {'.jpg', '.jpeg', '.png', '.webp', '.avif', '.gif'}
            archivos = [p for p in raiz.rglob('*') if p.is_file()]
            omitidos = 0
            # Leer/validar la respuesta remota antes de subir o cambiar archivos;
            # así un DTO incompatible no deja la migración a medias.
            tendencias = api_cliente.listar_tendencias()
            for archivo in archivos:
                if archivo.suffix.lower() not in extensiones or archivo.stat().st_size > 10 * 1024 * 1024:
                    omitidos += 1
                    continue
                ruta = archivo.relative_to(raiz).as_posix()
                with archivo.open('rb') as contenido:
                    subir_imagen(contenido, '', archivo.name, ruta_objeto=ruta)
                mapa[ruta] = url_publica(ruta)

            for pagina in range(1, 31):
                respuesta = api_cliente.listar_productos_catalogo(pagina=pagina, tamano=100)
                for p in respuesta.object_list:
                    if p.imagen and p.imagen.name in mapa:
                        api_cliente.actualizar_producto_catalogo(p.id, {
                            'nombre': p.nombre, 'slug': p.slug, 'descripcion': p.descripcion,
                            'tipo': p.tipo, 'categoriaId': p.categoria.id, 'estilo': p.estilo,
                            'temporada': p.temporada, 'color': p.color, 'composicion': p.composicion,
                            'precio': str(p.precio), 'unidades': p.unidades, 'imagen': mapa[p.imagen.name],
                            'esDestacado': p.es_destacado, 'esTendencia': p.es_tendencia, 'esNuevo': p.es_nuevo,
                        })
                if pagina >= respuesta.paginator.num_pages:
                    break

            for recurso in ('perfil', 'coleccion', 'diseno'):
                for fila in api_cliente.listar_datos_web(recurso):
                    datos = fila.get('datos', {})
                    cambio = False
                    if recurso == 'diseno' and str(datos.get('imagen', '')).startswith('/imagenes/'):
                        ruta_antigua = datos['imagen']
                        origen = settings.AI_BACKEND_URL.rstrip('/') + ruta_antigua
                        try:
                            respuesta = requests.get(origen, timeout=90)
                            respuesta.raise_for_status()
                            ruta_nueva = 'disenos/legado/' + ruta_antigua.removeprefix('/imagenes/')
                            datos['imagen'] = subir_imagen(
                                BytesIO(respuesta.content), 'disenos/legado',
                                Path(ruta_antigua).name, ruta_objeto=ruta_nueva,
                            )
                            cambio = True
                        except requests.RequestException:
                            self.stderr.write(self.style.WARNING(
                                'No se pudo recuperar una imagen generada antigua desde el backend activo; '
                                'el archivo puede no estar en este dispositivo.'
                            ))
                    for campo in ('imagen', 'avatar'):
                        if datos.get(campo) in mapa:
                            datos[campo] = mapa[datos[campo]]
                            cambio = True
                    if cambio:
                        api_cliente.guardar_dato_web(
                            recurso, fila['propietario'], fila['clave'], datos,
                        )
            for tendencia in tendencias:
                if tendencia.imagen and tendencia.imagen.name in mapa:
                    api_cliente.actualizar_tendencia(tendencia.id, {
                        'titulo': tendencia.nombre, 'slug': tendencia.slug,
                        'tipo': tendencia.tipo, 'temporada': tendencia.temporada,
                        'color': tendencia.color, 'popularidad': tendencia.popularidad,
                        'activa': tendencia.activa, 'orden': tendencia.orden,
                        'region': tendencia.region or 'GLOBAL',
                        'fuente': tendencia.fuente or 'OTRO',
                        'urlOrigen': tendencia.url_origen,
                        'imagenUrl': mapa[tendencia.imagen.name],
                        'colores': tendencia.color, 'estilo': tendencia.estilo,
                        'tela': tendencia.tela,
                    })
            mensaje = 'Migración de imágenes completada: %s archivos procesados y referencias actualizadas.' % len(mapa)
            if omitidos:
                mensaje += ' %s archivos se omitieron por formato no compatible o superar 10 MB.' % omitidos
            self.stdout.write(self.style.SUCCESS(mensaje))
        except api_cliente.ApiNoDisponible as exc:
            raise CommandError(str(exc)) from exc
        except OSError as exc:
            raise CommandError('No se pudo leer una imagen local de web/media.') from exc
