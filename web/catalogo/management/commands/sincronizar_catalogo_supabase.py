"""Copia el catálogo local a la API comercial respaldada por Supabase.

El comando es reejecutable: encuentra registros remotos por slug y conserva
las claves locales iniciales para que favoritos y colecciones existentes sigan
apuntando al mismo producto.
"""

from django.core.management.base import BaseCommand, CommandError

from catalogo import api_cliente
from catalogo.models import Categoria, Material, Producto
from tendencias.models import Tendencia


def _payload_producto(producto, categoria_id):
    """Normaliza campos legados antes de enviarlos al DTO de Spring."""
    tipo = (producto.tipo or '').strip().upper()
    if tipo not in {'PRENDA', 'TELA', 'ACCESORIO'}:
        categoria = (producto.categoria.nombre or '').casefold()
        tipo = 'TELA' if 'tela' in categoria else (
            'ACCESORIO' if 'accesorio' in categoria else 'PRENDA'
        )
    temporada = (producto.temporada or '').strip().upper()
    if temporada not in {'PV', 'OI', 'AT'}:
        temporada = 'AT'
    nombre = (producto.nombre or '').strip()
    descripcion = (producto.descripcion or '').strip()
    if not descripcion:
        descripcion = '%s disponible en el catálogo ATELIER.' % nombre
    return {
        'nombre': nombre,
        'slug': producto.slug,
        'descripcion': descripcion,
        'tipo': tipo,
        'categoriaId': categoria_id,
        'estilo': producto.estilo,
        'temporada': temporada,
        'color': producto.color,
        'composicion': producto.composicion,
        'precio': str(producto.precio),
        'unidades': producto.unidades,
        'imagen': producto.imagen.name if producto.imagen else '',
        'esDestacado': producto.es_destacado,
        'esTendencia': producto.es_tendencia,
        'esNuevo': producto.es_nuevo,
    }


class Command(BaseCommand):
    help = 'Sincroniza categorías y productos locales con el catálogo de Supabase.'

    def handle(self, *args, **options):
        remoto_categorias = {c.slug: c for c in api_cliente.listar_categorias_catalogo()}
        remoto_productos = {}
        for numero in range(1, 31):
            remoto_pagina = api_cliente.listar_productos_catalogo(pagina=numero, tamano=100)
            remoto_productos.update({p.slug: p for p in remoto_pagina.object_list})
            if numero >= remoto_pagina.paginator.num_pages:
                break
        lista_materiales = api_cliente.listar_materiales()
        remoto_materiales = {m.slug: m for m in lista_materiales if m.slug}
        claves_materiales = {(m.nombre.casefold(), m.color.casefold()) for m in lista_materiales}
        lista_tendencias = api_cliente.listar_tendencias()
        remoto_tendencias = {t.slug: t for t in lista_tendencias if t.slug}
        nombres_tendencias = {t.nombre.casefold() for t in lista_tendencias}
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
            categorias_api[categoria.slug] = remota

        for producto in Producto.objects.select_related('categoria').order_by('pk'):
            remota = remoto_productos.get(producto.slug)
            if remota is None:
                try:
                    remota = api_cliente.crear_producto_catalogo(
                        _payload_producto(
                            producto, categorias_api[producto.categoria.slug].id
                        )
                    )
                except api_cliente.ApiNoDisponible as exc:
                    raise CommandError(
                        'No se pudo migrar el producto "%s" (slug "%s"): %s'
                        % (producto.nombre, producto.slug, exc)
                    ) from exc
                productos_creados += 1

        materiales_creados = 0
        unidades = {'m': 'METRO', 'rollo': 'ROLLO', 'kg': 'KILOGRAMO', 'u': 'UNIDAD'}
        for material in Material.objects.order_by('pk'):
            slug = material.slug or ''
            clave_material = (material.nombre.casefold(), material.color.casefold())
            if slug in remoto_materiales or clave_material in claves_materiales:
                continue
            try:
                creado = api_cliente.crear_material({
                    'nombre': material.nombre, 'slug': slug or None,
                    'tipo': material.categoria or material.tipo_tela or 'Tela',
                    'color': material.color, 'composicion': material.composicion,
                    'tipoTela': material.tipo_tela, 'ubicacion': material.ubicacion,
                    'unidad': unidades.get(material.unidad_medida, 'METRO'),
                    'stock': str(material.cantidad), 'stockMinimo': str(material.stock_minimo),
                    'proveedor': '', 'precioUnitario': str(material.precio_unitario), 'activo': True,
                })
            except api_cliente.ApiNoDisponible as exc:
                raise CommandError('No se pudo migrar el material "%s": %s' % (material.nombre, exc)) from exc
            remoto_materiales[creado.slug] = creado
            claves_materiales.add(clave_material)
            materiales_creados += 1

        tendencias_creadas = 0
        regiones = {'europa': 'EUROPA', 'america': 'AMERICA', 'global': 'GLOBAL'}
        fuentes = {'pinterest': 'PINTEREST', 'tienda_marca': 'TIENDA_MARCA', 'otro': 'OTRO'}
        tipos = {'COLOR', 'TELA', 'ESTILO', 'PRENDA', 'TEMPORADA'}
        for tendencia in Tendencia.objects.order_by('pk'):
            if tendencia.slug in remoto_tendencias or tendencia.nombre.casefold() in nombres_tendencias:
                continue
            tipo = tendencia.tipo if tendencia.tipo in tipos else 'ESTILO'
            try:
                creada = api_cliente.crear_tendencia({
                    'titulo': tendencia.nombre, 'slug': tendencia.slug or None,
                    'tipo': tipo, 'temporada': tendencia.temporada, 'color': tendencia.color,
                    'popularidad': tendencia.popularidad, 'activa': tendencia.activa,
                    'orden': tendencia.orden, 'region': regiones.get('global', 'GLOBAL'),
                    'fuente': 'OTRO',
                    'urlOrigen': 'https://atelier.local/tendencias/' + (tendencia.slug or str(tendencia.pk)),
                    'imagenUrl': tendencia.imagen.name if tendencia.imagen else '',
                    'colores': tendencia.color, 'estilo': tendencia.nombre if tipo == 'ESTILO' else '',
                    'tela': tendencia.nombre if tipo == 'TELA' else '',
                })
            except api_cliente.ApiNoDisponible as exc:
                raise CommandError('No se pudo migrar la tendencia "%s": %s' % (tendencia.nombre, exc)) from exc
            remoto_tendencias[creada.slug] = creada
            nombres_tendencias.add(tendencia.nombre.casefold())
            tendencias_creadas += 1

        self.stdout.write(self.style.SUCCESS(
            'Datos de negocio sincronizados: %s categorías, %s productos, %s materiales y %s tendencias nuevos.'
            % (categorias_creadas, productos_creados, materiales_creados, tendencias_creadas)
        ))
