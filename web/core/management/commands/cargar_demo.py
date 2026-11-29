"""Datos de demostración exclusivamente locales (usuarios y auditoría de la web).

El catálogo, el inventario y las tendencias ya no se cargan aquí: viven en
Supabase y la web los lee desde la API REST. Este comando solo crea cuentas,
colecciones de ejemplo y una propuesta para el historial del diseñador.
"""

from pathlib import Path

from django.conf import settings
from django.contrib.auth import get_user_model
from django.core.management.base import BaseCommand

from catalogo import api_cliente
from core import placeholder
from cuentas.models import Coleccion
from disenador.models import Conversacion, Mensaje, PropuestaDiseno

Usuario = get_user_model()


class Command(BaseCommand):
    help = 'Carga datos de demostración locales sin duplicarlos.'

    def handle(self, *args, **options):
        creados = []

        if not Usuario.objects.filter(username='admin').exists():
            Usuario.objects.create_superuser('admin', 'admin@atelier.local', 'admin')
            creados.append('superusuario "admin"')

        if not Usuario.objects.filter(username='atelier_demo').exists():
            Usuario.objects.create_user('atelier_demo', 'demo@atelier.local', 'demo12345')
            creados.append('usuario demo "atelier_demo"')

        self._colecciones(creados)
        demo, _ = Usuario.objects.get_or_create(username='atelier_demo')
        self._propuesta_demo(demo, creados)

        if creados:
            self.stdout.write(self.style.SUCCESS('Datos de demostración creados:'))
            for nombre in creados:
                self.stdout.write(f'  · {nombre}')
        else:
            self.stdout.write(self.style.WARNING(
                'Los datos de demostración ya estaban cargados. No se duplicó nada.'
            ))

    def _crear(self, modelo, clave, valores, creados, etiqueta=None):
        objeto, creado = modelo.objects.get_or_create(**clave, defaults=valores)
        if creado:
            creados.append(etiqueta or str(objeto))
        return objeto, creado

    def _slugs_disponibles(self):
        """Toma las primeras prendas reales de la API para las colecciones."""
        try:
            return [p.slug for p in api_cliente.listar_todas_prendas()]
        except api_cliente.ApiNoDisponible:
            return []

    def _colecciones(self, creados):
        colecciones = [
            ('Atemporal con carácter', 'Clásicos depurados para un guardarropa que no envejece.', '#2E4A66'),
            ('Verano en lino', 'Luz, ligereza y fibras naturales para los días cálidos.', '#8AA1B4'),
            ('Noche de bordeaux', 'Una paleta profunda para salir: seda, sastrería y tonos vinos.', '#5D4037'),
            ('Uniforme urbano', 'Prendas versátiles con silueta editorial para la ciudad.', '#37474F'),
        ]
        slugs = self._slugs_disponibles()
        for nombre, descripcion, tono in colecciones:
            objeto, creado = self._crear(
                Coleccion,
                {'nombre': nombre, 'usuario': None},
                {'descripcion': descripcion, 'es_recomendada': True},
                creados,
            )
            if creado:
                portada = Path(settings.MEDIA_ROOT) / 'colecciones' / f'{objeto.slug}.jpg'
                if portada.is_file():
                    objeto.imagen = f'colecciones/{objeto.slug}.jpg'
                else:
                    objeto.imagen = placeholder.generar_textura_ancha(
                        f'colecciones/{objeto.slug}', color_inicio=tono
                    )
                objeto.save(update_fields=['imagen'])
            if slugs and not objeto.productos_slugs:
                objeto.productos_slugs = slugs[:4]
                objeto.save(update_fields=['productos_slugs'])

    def _propuesta_demo(self, usuario, creados):
        if PropuestaDiseno.objects.filter(usuario=usuario).exists():
            return
        conversacion = Conversacion.objects.create(
            usuario=usuario, titulo='Cápsula de verano en lino'
        )
        Mensaje.objects.create(
            conversacion=conversacion,
            rol=Mensaje.Rol.USUARIO,
            texto='Vestido largo de lino con cuello redondo para primavera-verano.',
        )
        propuesta = PropuestaDiseno(
            usuario=usuario,
            conversacion=conversacion,
            prompt='Vestido largo de lino con cuello redondo para primavera-verano.',
            tipo_prenda='vestido',
            estilo='boho',
            temporada='Primavera-Verano',
            calidad='editorial',
            paleta='azul marino, blanco',
            resultado_resumen='Sugerencia: vestido fluido en lino beige con cintura drapeada.',
            es_favorita=True,
            es_demo=True,
        )
        propuesta.imagen = placeholder.generar_textura_tela(
            'propuestas/capsula_verano_lino', color_inicio='#8AA1B4'
        )
        propuesta.save()
        Mensaje.objects.create(
            conversacion=conversacion,
            rol=Mensaje.Rol.ASISTENTE,
            texto='Te dejé tres ideas de vestido de lino. La primera está marcada como favorita.',
        )
        creados.append('propuesta de demostración para "atelier_demo"')
