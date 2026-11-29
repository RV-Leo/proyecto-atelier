"""Pruebas de core: portada, informes y panel sobre la API, sin catálogo local."""

from io import StringIO

from django.contrib.auth import get_user_model
from django.core.management import call_command
from django.db import connection
from django.test import TestCase
from django.urls import reverse

from catalogo.fakes_api import api_caida, api_simulada, material, prenda, tendencia
from core.management.commands.cargar_demo import Command as CargarDemo


class InicioTests(TestCase):
    """La portada, los informes y el panel combinan la API con datos locales."""

    def setUp(self):
        self.enterContext(api_simulada(
            prendas=[prenda(id=155, nombre='Vestido boho de lino', slug='vestido-boho-de-lino')],
            materiales=[material(id=5, nombre='Lino natural', estado='DISPONIBLE')],
            tendencias=[tendencia(id=1, titulo='Boho contemporáneo')],
        ))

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

    def test_inicio_muestra_prendas_de_la_api(self):
        respuesta = self.client.get(reverse('core:inicio'))
        self.assertContains(respuesta, 'Vestido boho de lino')

    def test_api_caida_muestra_aviso_en_la_portada(self):
        with api_caida('Backend sin conexión'):
            respuesta = self.client.get(reverse('core:inicio'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'El catálogo no está disponible')
        self.assertContains(respuesta, 'Backend sin conexión')

    def test_informes_requieren_autenticacion(self):
        respuesta = self.client.get(reverse('informes:informes'))
        self.assertEqual(respuesta.status_code, 302)
        self.assertIn(reverse('cuentas:acceder'), respuesta.url)

    def test_informes_solo_para_administradores(self):
        get_user_model().objects.create_user('clienta', password='clave-segura-123')
        self.client.login(username='clienta', password='clave-segura-123')
        self.assertEqual(self.client.get(reverse('informes:informes')).status_code, 403)

    def test_informes_para_administrador(self):
        get_user_model().objects.create_user(
            'admin_web', password='clave-segura-123', is_staff=True
        )
        self.client.login(username='admin_web', password='clave-segura-123')
        respuesta = self.client.get(reverse('informes:informes'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Informes')
        self.assertEqual(respuesta.context['total_productos'], 1)
        self.assertEqual(respuesta.context['total_materiales'], 1)
        self.assertEqual(respuesta.context['total_tendencias'], 1)

    def test_panel_administrativo_usa_la_api(self):
        get_user_model().objects.create_user(
            'admin_web', password='clave-segura-123', is_staff=True
        )
        self.client.login(username='admin_web', password='clave-segura-123')
        respuesta = self.client.get(reverse('panel:inicio'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Panel administrativo')
        self.assertEqual(respuesta.context['productos'], 1)

    def test_no_hay_tablas_de_catalogo_en_django(self):
        tablas = set(connection.introspection.table_names())
        self.assertNotIn('catalogo_producto', tablas)
        self.assertNotIn('catalogo_material', tablas)
        self.assertNotIn('catalogo_categoria', tablas)
        self.assertNotIn('tendencias_tendencia', tablas)


class CargarDemoTests(TestCase):
    """El comando de demostración ya no copia el catálogo a SQLite."""

    def test_carga_y_es_idempotente(self):
        with api_simulada(
            prendas=[prenda(id=1, nombre='Vestido largo fluido', slug='vestido-largo-fluido')]
        ):
            cargar = CargarDemo()
            cargar.handle()
            cargar.handle()  # no debe duplicar

        self.assertTrue(get_user_model().objects.filter(username='atelier_demo').exists())
        self.assertTrue(get_user_model().objects.get(username='admin').is_superuser)
        from cuentas.models import Coleccion
        self.assertEqual(Coleccion.objects.filter(es_recomendada=True).count(), 4)
        self.assertEqual(
            Coleccion.objects.get(nombre='Verano en lino').productos_slugs,
            ['vestido-largo-fluido'],
        )
        tablas = set(connection.introspection.table_names())
        self.assertNotIn('catalogo_producto', tablas)


class CrearAdminTests(TestCase):
    def test_crear_admin_idempotente(self):
        llamada = StringIO()
        call_command('crear_admin', stdout=llamada)
        self.assertTrue(get_user_model().objects.filter(username='admin', is_superuser=True).exists())
        call_command('crear_admin', stdout=llamada)
        self.assertEqual(get_user_model().objects.filter(username='admin').count(), 1)
