"""Copia el catálogo local a la API comercial respaldada por Supabase.

El comando es reejecutable: encuentra registros remotos por slug y conserva
las claves locales iniciales para que favoritos y colecciones existentes sigan
apuntando al mismo producto.
"""

from django.core.management.base import BaseCommand, CommandError

from catalogo import api_cliente
from catalogo.models import Categoria, Producto


class Command(BaseCommand):
    help = 'Sincroniza categorías y productos locales con el catálogo de Supabase.'

    def handle(self, *args, **options):
        remoto_categorias = {c.slug: c for c in api_cliente.listar_categorias_catalogo()}
        remoto_pagina = api_cliente.listar_productos_catalogo(pagina=1, tamano=100)
        remoto_productos = {p.slug: p for p in remoto_pagina.object_list}
        categorias_api = {}
        categorias_creadas = 0
        productos_creados = 0

        for categoria in Categoria.objects.order_by('pk'):
            remota = remoto_categorias.get(categoria.slug)
            if remota is None:
                remota = api_cliente.crear_categoria_catalogo({
                    'nombre': categoria.nombre,
                    'slug': categoria.slug,
                    'descripcion': categoria.descripcion,
                    'orden': categoria.orden,
                })
                categorias_creadas += 1
            if remota.id != categoria.pk:
                raise CommandError(
                    'El ID remoto de la categoría "%s" no coincide con el local. '
                    'Se detuvo para proteger las relaciones existentes.'
                    % categoria.nombre
                )
            categorias_api[categoria.slug] = remota

        for producto in Producto.objects.select_related('categoria').order_by('pk'):
            remota = remoto_productos.get(producto.slug)
            if remota is None:
                try:
                    remota = api_cliente.crear_producto_catalogo({
                        'nombre': producto.nombre,
                        'slug': producto.slug,
                        'descripcion': producto.descripcion,
                        'tipo': producto.tipo,
                        'categoriaId': categorias_api[producto.categoria.slug].id,
                        'estilo': producto.estilo,
                        'temporada': producto.temporada,
                        'color': producto.color,
                        'composicion': producto.composicion,
                        'precio': str(producto.precio),
                        'unidades': producto.unidades,
                        'imagen': producto.imagen.name if producto.imagen else '',
                        'esDestacado': producto.es_destacado,
                        'esTendencia': producto.es_tendencia,
                        'esNuevo': producto.es_nuevo,
                    })
                except api_cliente.ApiNoDisponible as exc:
                    raise CommandError(str(exc)) from exc
                productos_creados += 1
            if remota.id != producto.pk:
                raise CommandError(
                    'El ID remoto del producto "%s" no coincide con el local. '
                    'Se detuvo para proteger favoritos y colecciones.'
                    % producto.nombre
                )

        self.stdout.write(self.style.SUCCESS(
            'Catálogo sincronizado: %s categorías nuevas y %s productos nuevos.'
            % (categorias_creadas, productos_creados)
        ))
