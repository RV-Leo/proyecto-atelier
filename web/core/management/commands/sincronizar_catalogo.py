"""Copia el catálogo de negocio desde la API de Spring Boot a las tablas locales.

La base PostgreSQL (ahora en Supabase) es la fuente de verdad. Django conserva
sus modelos y su SQLite por razones de tiempo, pero esos modelos pasan a ser un
*read model*: este comando los llena desde la API sin tocar vistas ni plantillas.

Uso:
    python manage.py sincronizar_catalogo

No sobrescribe los campos puramente visuales que viven solo en Django
(imágenes, precios, unidades, flags, temporada, categoría ya asignada) para no
arruinar los datos de demostración. Si el backend está caído, termina con un
CommandError y no modifica nada.
"""

from decimal import Decimal, InvalidOperation

from django.core.management.base import BaseCommand, CommandError
from django.db import transaction
from django.utils.text import slugify

from catalogo import api_cliente
from catalogo.models import Categoria, Material, Producto
from tendencias.models import Tendencia


UNIDADES = {
    'METRO': 'm',
    'ROLLO': 'rollo',
    'KILOGRAMO': 'kg',
    'UNIDAD': 'u',
}


def _texto(valor, longitud):
    """Recorta un texto al tamaño de la columna destino."""
    return (valor or '')[:longitud]


def _decimal(valor, defecto=Decimal('0.00')):
    """Convierte el número de la API a Decimal de dos decimales."""
    try:
        return Decimal(str(valor)).quantize(Decimal('0.01'))
    except (InvalidOperation, TypeError, ValueError):
        return defecto


class Command(BaseCommand):
    help = 'Sincroniza prendas, materiales y tendencias desde la API del backend.'

    def handle(self, *args, **options):
        try:
            prendas = self._todas_las_prendas()
            materiales = api_cliente.listar_materiales()
            tendencias = api_cliente.listar_tendencias()
        except api_cliente.ApiNoDisponible as exc:
            raise CommandError(f'No se pudo consultar el backend: {exc}') from exc

        with transaction.atomic():
            nuevas, actualizadas = self._sincronizar_prendas(prendas)
            mat_nuevos, mat_actualizados = self._sincronizar_materiales(materiales)
            ten_nuevas, ten_actualizadas = self._sincronizar_tendencias(tendencias)

        self.stdout.write(self.style.SUCCESS(
            'Catálogo sincronizado: '
            f'{nuevas} prendas nuevas / {actualizadas} actualizadas; '
            f'{mat_nuevos} materiales nuevos / {mat_actualizados} actualizados; '
            f'{ten_nuevas} tendencias nuevas / {ten_actualizadas} actualizadas.'
        ))
        self.stdout.write(self.style.WARNING(
            'Las imágenes no se copian: se conservan las de web/media/.'
        ))

    @staticmethod
    def _todas_las_prendas():
        """Recorre todas las páginas; sin parámetros la API devuelve todo, pero
        con más de 100 prendas hay que paginar para no perder filas."""
        todas = []
        pagina = 1
        while pagina <= 100:
            resultado = api_cliente.listar_prendas(pagina=pagina, tamano=100)
            todas.extend(resultado.object_list)
            if resultado.ultima or not resultado.object_list:
                break
            pagina += 1
        return todas

    def _sincronizar_prendas(self, prendas):
        nuevas = actualizadas = 0
        for prenda in prendas:
            slug = prenda.slug or slugify(prenda.nombre)
            if not slug:
                continue

            nombre_categoria = _texto((prenda.tipo or 'Prenda').capitalize(), 80)
            categoria, _ = Categoria.objects.get_or_create(
                nombre=nombre_categoria,
                defaults={'slug': slugify(prenda.tipo or 'prenda')},
            )

            campos_api = {
                'nombre': _texto(prenda.nombre, 120),
                'descripcion': _texto(prenda.descripcion, 2000),
                'tipo': Producto.Tipo.PRENDA,
                'estilo': _texto(prenda.estilo, 80),
                'color': _texto(prenda.colores, 60),
                'composicion': _texto(prenda.tela, 120),
            }
            valores = {
                **campos_api,
                'categoria': categoria,
                'precio': Decimal('0.00'),
                'unidades': 0,
                'temporada': Producto.Temporada.ATEMPORAL,
                'es_nuevo': True,
            }
            objeto, creado = Producto.objects.get_or_create(slug=slug, defaults=valores)
            if creado:
                nuevas += 1
                continue

            cambios = [
                campo for campo, valor in campos_api.items()
                if valor and getattr(objeto, campo) != valor
            ]
            if cambios:
                for campo in cambios:
                    setattr(objeto, campo, campos_api[campo])
                objeto.save(update_fields=cambios)
                actualizadas += 1
        return nuevas, actualizadas

    def _sincronizar_materiales(self, materiales):
        nuevas = actualizadas = 0
        for material in materiales:
            base = f'{material.nombre}-{material.color}' if material.color else material.nombre
            slug = _texto(slugify(base), 140)
            if not slug:
                continue

            campos = {
                'categoria': _texto(material.categoria, 80).capitalize(),
                'nombre': _texto(material.nombre, 120),
                'color': _texto(material.color, 60),
                'tipo_tela': _texto(material.tipo_tela, 80),
                'cantidad': _decimal(material.stock),
                'stock_minimo': _decimal(material.stock_minimo),
                'precio_unitario': _decimal(material.precio_unitario),
                'unidad_medida': UNIDADES.get((material.unidad or '').upper(), 'm'),
                'ubicacion': _texto(material.proveedor, 80),
            }
            objeto, creado = Material.objects.get_or_create(slug=slug, defaults=campos)
            if creado:
                nuevas += 1
                continue

            cambios = [
                campo for campo, valor in campos.items()
                if getattr(objeto, campo) != valor
            ]
            if cambios:
                for campo in cambios:
                    setattr(objeto, campo, campos[campo])
                objeto.save(update_fields=cambios)
                actualizadas += 1
        return nuevas, actualizadas

    def _sincronizar_tendencias(self, tendencias):
        nuevas = actualizadas = 0
        for tendencia in tendencias:
            titulo = _texto(tendencia.titulo, 100)
            if not titulo:
                continue
            slug = _texto(slugify(titulo), 120)
            if not slug:
                continue

            descripcion = ' / '.join(filter(None, (
                tendencia.estilo, tendencia.tela, tendencia.colores
            )))
            campos = {
                'nombre': titulo,
                'descripcion': _texto(descripcion, 2000),
                'tipo': Tendencia.Tipo.ESTILO,
                'color': _texto(tendencia.colores.split(',')[0].strip(), 20),
            }
            objeto, creado = Tendencia.objects.get_or_create(
                slug=slug,
                defaults={**campos, 'activa': True},
            )
            if creado:
                nuevas += 1
                continue

            cambios = [
                campo for campo, valor in campos.items()
                if getattr(objeto, campo) != valor
            ]
            if cambios:
                for campo in cambios:
                    setattr(objeto, campo, campos[campo])
                objeto.save(update_fields=cambios)
                actualizadas += 1
        return nuevas, actualizadas
