"""Pruebas de core: portada, informes y sincronización del catálogo."""

from io import StringIO
from unittest.mock import patch

from django.contrib.auth import get_user_model
from django.core.management import call_command
from django.core.management.base import CommandError
from django.test import TestCase
from django.urls import reverse

from catalogo.api_cliente import (
    ApiNoDisponible,
    Material as MaterialApi,
    Pagina,
    Paginador,
    Prenda as PrendaApi,
    Tendencia as TendenciaApi,
)
from catalogo.models import Categoria, Material, Producto
from core.management.commands.cargar_demo import Command as CargarDemo
from tendencias.models import Tendencia


def _pagina_api(items):
    return Pagina(
        object_list=items,
        number=1,
        tamano=max(len(items), 1),
        paginator=Paginador(count=len(items), num_pages=1),
        primera=True,
        ultima=True,
    )


class InicioTests(TestCase):
    """La portada lee el read model local, que llena sincronizar_catalogo."""

    def setUp(self):
        categoria = Categoria.objects.create(nombre='Vestidos')
        Producto.objects.create(
            nombre='Vestido Largo', descripcion='fluido', categoria=categoria,
            precio='10.00', es_nuevo=True,
        )

    def test_inicio_publico_responde(self):
        respuesta = self.client.get(reverse('core:inicio'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'ATELIER')
        self.assertContains(respuesta, 'Del hilo a la idea')

    def test_portada_invita_a_iniciar_sesion_o_crear_cuenta(self):
        respuesta = self.client.get(reverse('core:inicio'))
        self.assertContains(respuesta, 'Iniciar sesión')
        self.assertContains(respuesta, 'Crear cuenta')
        self.assertContains(respuesta, reverse('cuentas:acceder'))
        self.assertContains(respuesta, reverse('cuentas:registro'))

    def test_inicio_muestra_prendas_del_read_model(self):
        respuesta = self.client.get(reverse('core:inicio'))
        self.assertContains(respuesta, 'Vestido Largo')

    def test_informes_requieren_autenticacion(self):
        respuesta = self.client.get(reverse('informes:informes'))
        self.assertEqual(respuesta.status_code, 302)
        self.assertIn(reverse('cuentas:acceder'), respuesta.url)

    def test_informes_solo_para_administradores(self):
        Usuario = get_user_model()
        Usuario.objects.create_user('clienta', password='clave-segura-123')
        self.client.login(username='clienta', password='clave-segura-123')
        self.assertEqual(self.client.get(reverse('informes:informes')).status_code, 403)

    def test_informes_para_administrador(self):
        Usuario = get_user_model()
        Usuario.objects.create_user(
            'admin_web', password='clave-segura-123', is_staff=True
        )
        self.client.login(username='admin_web', password='clave-segura-123')
        respuesta = self.client.get(reverse('informes:informes'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Informes')


class SincronizarCatalogoTests(TestCase):
    """El comando copia la API al SQLite sin tocar los campos visuales."""

    def setUp(self):
        self.prenda = PrendaApi(
            id=155, nombre='Vestido boho de lino', slug='vestido-boho-de-lino',
            tipo='vestido', estilo='boho', colores='crudo', tela='lino',
            descripcion='De lino natural', estado='GENERADA',
        )
        self.material = MaterialApi(
            id=5, nombre='Lino natural', tipo='Telas', color='crudo',
            unidad='METRO', stock=30, stock_minimo=5, estado='DISPONIBLE',
            proveedor='Proveedor Andino', precio_unitario=12.5,
        )
        self.tendencia = TendenciaApi(
            id=1, titulo='Boho contemporáneo', colores='terracota',
            estilo='boho', tela='lino',
        )

    def _sincronizar(self, prendas=None, materiales=None, tendencias=None):
        salida = StringIO()
        with (
            patch(
                'core.management.commands.sincronizar_catalogo.api_cliente.listar_prendas',
                return_value=_pagina_api(
                    [self.prenda] if prendas is None else prendas
                ),
            ),
            patch(
                'core.management.commands.sincronizar_catalogo.api_cliente.listar_materiales',
                return_value=[self.material] if materiales is None else materiales,
            ),
            patch(
                'core.management.commands.sincronizar_catalogo.api_cliente.listar_tendencias',
                return_value=[self.tendencia] if tendencias is None else tendencias,
            ),
        ):
            call_command('sincronizar_catalogo', stdout=salida)
        return salida.getvalue()

    def test_crea_el_read_model_desde_la_api(self):
        self._sincronizar()

        producto = Producto.objects.get(slug='vestido-boho-de-lino')
        self.assertEqual(producto.nombre, 'Vestido boho de lino')
        self.assertEqual(producto.composicion, 'lino')
        self.assertEqual(producto.categoria.nombre, 'Vestido')
        self.assertTrue(producto.es_nuevo)
        self.assertEqual(producto.precio, 0)

        material = Material.objects.get(nombre='Lino natural')
        self.assertEqual(material.cantidad, 30)
        self.assertEqual(material.unidad_medida, 'm')
        self.assertEqual(material.ubicacion, 'Proveedor Andino')

        tendencia = Tendencia.objects.get(nombre='Boho contemporáneo')
        self.assertEqual(tendencia.descripcion, 'boho / lino / terracota')

    def test_es_idempotente(self):
        self._sincronizar()
        salida = self._sincronizar()

        self.assertIn('0 prendas nuevas', salida)
        self.assertEqual(Producto.objects.count(), 1)
        self.assertEqual(Material.objects.count(), 1)
        self.assertEqual(Tendencia.objects.count(), 1)

    def test_actualiza_datos_de_negocio_y_conserva_los_locales(self):
        self._sincronizar()
        producto = Producto.objects.get(slug='vestido-boho-de-lino')
        producto.precio = '99.00'
        producto.unidades = 7
        producto.imagen = 'productos/foto.jpg'
        producto.save(update_fields=['precio', 'unidades', 'imagen'])

        cambiada = PrendaApi(
            id=self.prenda.id, nombre='Vestido boho revisado', slug=self.prenda.slug,
            tipo='vestido', estilo='boho', colores='crudo', tela='lino',
            descripcion='Lino lavado', estado='GENERADA',
        )
        self._sincronizar(prendas=[cambiada])

        producto.refresh_from_db()
        self.assertEqual(producto.nombre, 'Vestido boho revisado')
        self.assertEqual(producto.descripcion, 'Lino lavado')
        self.assertEqual(producto.precio, 99)
        self.assertEqual(producto.unidades, 7)
        self.assertEqual(producto.imagen.name, 'productos/foto.jpg')

    def test_api_caida_no_modifica_nada(self):
        with (
            patch(
                'core.management.commands.sincronizar_catalogo.api_cliente.listar_prendas',
                side_effect=ApiNoDisponible('API caída'),
            ),
            patch(
                'core.management.commands.sincronizar_catalogo.api_cliente.listar_materiales',
                return_value=[],
            ),
            patch(
                'core.management.commands.sincronizar_catalogo.api_cliente.listar_tendencias',
                return_value=[],
            ),
        ):
            with self.assertRaises(CommandError):
                call_command('sincronizar_catalogo', stdout=StringIO())

        self.assertFalse(Producto.objects.exists())
        self.assertFalse(Material.objects.exists())
        self.assertFalse(Tendencia.objects.exists())


class CargarDemoTests(TestCase):
    def test_carga_y_es_idempotente(self):
        cargar = CargarDemo()
        cargar.handle()
        cargar.handle()  # no debe duplicar

        self.assertEqual(Categoria.objects.filter(nombre='Vestidos').count(), 1)
        self.assertTrue(Producto.objects.exists())
        self.assertTrue(Tendencia.objects.exists())
        self.assertEqual(Producto.objects.filter(nombre='Vestido largo fluido').count(), 1)


class CrearAdminTests(TestCase):
    def test_crear_admin_idempotente(self):
        llamada = StringIO()
        call_command('crear_admin', stdout=llamada)
        self.assertTrue(get_user_model().objects.filter(username='admin', is_superuser=True).exists())
        call_command('crear_admin', stdout=llamada)
        self.assertEqual(get_user_model().objects.filter(username='admin').count(), 1)
