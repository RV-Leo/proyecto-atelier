"""Pruebas del catálogo: adaptadores, vistas sobre la API y cliente HTTP."""

from datetime import datetime, timedelta, timezone
from unittest.mock import patch

import requests
from django.contrib.auth import get_user_model
from django.test import SimpleTestCase, TestCase
from django.urls import reverse

from . import api_cliente
from .api_cliente import ApiNoDisponible
from .fakes_api import api_caida, api_simulada, material, prenda


class AdaptadoresTests(SimpleTestCase):
    """La web muestra solo datos reales devueltos por la API."""

    def test_imagen_url_del_backend_se_expone_como_url_de_plantilla(self):
        item = api_cliente.Prenda.desde_api({
            'id': 155, 'nombre': 'Vestido boho', 'slug': 'vestido-boho',
            'tipoPrenda': 'vestido', 'imagenUrl': '/imagenes/2026-11-17/foto.jpg',
        })
        self.assertEqual(item.imagen.url, 'http://localhost:8080/imagenes/2026-11-17/foto.jpg')

    def test_estado_nuevo_se_deriva_de_la_fecha_de_creacion(self):
        reciente = (datetime.now(timezone.utc) - timedelta(days=2)).isoformat()
        item = api_cliente.Prenda.desde_api({
            'id': 1, 'nombre': 'Nueva', 'slug': 'nueva', 'creadoEn': reciente,
        })
        self.assertTrue(item.es_nuevo)
        self.assertEqual(item.estado_visual, 'nuevo')

    def test_sin_datos_de_precio_no_se_inventa_un_valor(self):
        item = api_cliente.Prenda.desde_api({'id': 1, 'nombre': 'Prenda', 'slug': 'prenda'})
        self.assertEqual(item.precio, '')
        self.assertEqual(item.unidades, '')
        self.assertIsNone(item.imagen)

    def test_tendencia_deriva_tipo_y_no_publica_popularidad(self):
        tendencia = api_cliente.Tendencia.desde_api({
            'id': 3, 'titulo': 'Azul profundo', 'colores': 'azul, marfil',
        })
        self.assertEqual(tendencia.tipo, 'COLOR')
        self.assertEqual(tendencia.get_tipo_display(), 'Color')
        self.assertIsNone(tendencia.popularidad)

    def test_material_expone_estado_para_css(self):
        item = api_cliente.Material.desde_api({'id': 1, 'nombre': 'Lino', 'estado': 'BAJO'})
        self.assertTrue(item.stock_bajo)
        self.assertEqual(item.estado_css, 'bajo')


class VistasTests(TestCase):
    """Las vistas leen el catálogo desde la API; no hay tablas locales."""

    def setUp(self):
        self.vestido = prenda(
            id=1, nombre='Vestido Largo', slug='vestido-largo', tipo='PRENDA',
            descripcion='fluido y ligero', estilo='romántico',
        )
        self.tela = prenda(
            id=2, nombre='Lino Natural', slug='lino-natural', tipo='TELA',
            descripcion='fibra vegetal', estilo='boho',
        )
        self.material_bajo = material(id=3, nombre='Lino', estado='BAJO')

    def test_lista_responde(self):
        with api_simulada(prendas=[self.vestido, self.tela]):
            respuesta = self.client.get(reverse('catalogo:lista'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Vestido Largo')
        self.assertContains(respuesta, 'Lino Natural')
        self.assertContains(respuesta, '2 prendas')

    def test_busqueda_filtra_en_la_api(self):
        with api_simulada(prendas=[self.vestido, self.tela]):
            respuesta = self.client.get(reverse('catalogo:lista'), {'q': 'vegetal'})
        self.assertContains(respuesta, 'Lino Natural')
        self.assertNotContains(respuesta, 'Vestido Largo')

    def test_filtro_por_tipo_filtra_en_la_api(self):
        with api_simulada(prendas=[self.vestido, self.tela]):
            respuesta = self.client.get(reverse('catalogo:lista'), {'tipo': 'TELA'})
        self.assertContains(respuesta, 'Lino Natural')
        self.assertNotContains(respuesta, 'Vestido Largo')

    def test_el_formulario_ofrece_los_tipos_de_la_api(self):
        with api_simulada(prendas=[self.vestido, self.tela]):
            respuesta = self.client.get(reverse('catalogo:lista'))
        self.assertContains(respuesta, 'value="PRENDA"')
        self.assertContains(respuesta, 'value="TELA"')

    def test_paginacion(self):
        prendas = [self.vestido, self.tela] + [
            prenda(id=n, nombre=f'Prenda {n:02d}', slug=f'prenda-{n:02d}')
            for n in range(3, 21)
        ]
        with api_simulada(prendas=prendas):
            respuesta = self.client.get(reverse('catalogo:lista'), {'pagina': '2'})
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.context['pagina'].number, 2)
        self.assertEqual(len(respuesta.context['pagina'].object_list), 8)

    def test_api_caida_muestra_aviso_en_lugar_de_error_500(self):
        with api_caida('Backend sin conexión'):
            respuesta = self.client.get(reverse('catalogo:lista'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'No se pudo cargar el catálogo')
        self.assertContains(respuesta, 'Backend sin conexión')

    def test_detalle_responde(self):
        with api_simulada(prendas=[self.vestido]):
            respuesta = self.client.get(reverse('catalogo:detalle', args=[self.vestido.slug]))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Vestido Largo')
        self.assertContains(respuesta, 'fluido y ligero')

    def test_detalle_slug_inexistente(self):
        with api_simulada(prendas=[self.vestido]):
            respuesta = self.client.get(reverse('catalogo:detalle', args=['no-existe']))
        self.assertEqual(respuesta.status_code, 404)

    def test_inventario_requiere_sesion(self):
        respuesta = self.client.get(reverse('catalogo:inventario'))
        self.assertEqual(respuesta.status_code, 302)
        self.assertIn(reverse('cuentas:acceder'), respuesta.url)

    def test_inventario_para_usuario_autenticado(self):
        get_user_model().objects.create_user('clienta', password='clave-segura-123')
        self.client.login(username='clienta', password='clave-segura-123')
        with api_simulada(materiales=[self.material_bajo]):
            respuesta = self.client.get(reverse('catalogo:inventario'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Inventario de materiales')
        self.assertContains(respuesta, 'Lino')

    def test_inventario_filtra_stock_bajo(self):
        get_user_model().objects.create_user('clienta', password='clave-segura-123')
        self.client.login(username='clienta', password='clave-segura-123')
        materiales = [self.material_bajo, material(id=4, nombre='Seda', estado='DISPONIBLE')]
        with api_simulada(materiales=materiales):
            respuesta = self.client.get(reverse('catalogo:inventario'), {'estado': 'bajo'})
        self.assertEqual(len(respuesta.context['materiales']), 1)
        self.assertContains(respuesta, 'Lino')
        self.assertNotContains(respuesta, 'Seda')


class ClienteApiTests(SimpleTestCase):
    """Contrato HTTP con Spring Boot: autenticación, mapeo y errores."""

    @patch('catalogo.api_cliente.requests.get')
    def test_listar_prendas_mapea_la_respuesta(self, get):
        get.return_value.status_code = 200
        get.return_value.json.return_value = {
            'items': [{
                'id': 28,
                'nombre': 'Vestido Largo',
                'slug': 'vestido-largo',
                'tipoPrenda': 'vestido',
                'estilo': 'romántico',
                'colores': 'marfil',
                'tela': 'lino',
                'descripcion': 'fluido y ligero',
                'estado': 'ANALIZADA',
                'imagenUrl': '/imagenes/2026-11-17/foto.jpg',
            }],
            'pagina': 1, 'tamano': 12, 'total': 1, 'totalPaginas': 1,
            'primera': True, 'ultima': True,
        }

        pagina = api_cliente.listar_prendas()

        self.assertEqual(pagina.paginator.count, 1)
        self.assertEqual(pagina.number, 1)
        self.assertEqual(pagina.object_list[0].nombre, 'Vestido Largo')
        self.assertEqual(pagina.object_list[0].tipo, 'vestido')
        self.assertEqual(pagina.object_list[0].get_estado_display(), 'Analizada')
        self.assertEqual(pagina.object_list[0].imagen_url, '/imagenes/2026-11-17/foto.jpg')
        self.assertEqual(get.call_args.kwargs['auth'], ('atelier', 'atelier-dev'))
        self.assertEqual(get.call_args.kwargs['params']['pagina'], 1)

    @patch('catalogo.api_cliente.requests.get')
    def test_obtener_por_slug_inexistente_devuelve_none(self, get):
        get.return_value.status_code = 404
        self.assertIsNone(api_cliente.obtener_por_slug('no-existe'))

    @patch('catalogo.api_cliente.requests.get')
    def test_error_http_lanza_api_no_disponible(self, get):
        get.return_value.status_code = 500
        with self.assertRaises(ApiNoDisponible):
            api_cliente.listar_prendas()

    @patch('catalogo.api_cliente.requests.get')
    def test_error_de_red_lanza_api_no_disponible(self, get):
        get.side_effect = requests.ConnectionError('sin conexión')
        with self.assertRaises(ApiNoDisponible):
            api_cliente.listar_prendas()

    @patch('catalogo.api_cliente.requests.get')
    def test_listar_materiales_mapea_y_traduce_el_estado(self, get):
        get.return_value.status_code = 200
        get.return_value.json.return_value = {
            'items': [{
                'id': 5,
                'nombre': 'Lino',
                'tipo': 'Telas',
                'color': 'Natural',
                'unidad': 'METRO',
                'stock': 40,
                'stockMinimo': 10,
                'estado': 'DISPONIBLE',
                'proveedor': 'Proveedor Andino',
                'precioUnitario': 12.5,
                'activo': True,
            }],
        }

        materiales = api_cliente.listar_materiales(estado='disponible')

        self.assertEqual(get.call_args.kwargs['params']['estado'], 'DISPONIBLE')
        self.assertEqual(materiales[0].nombre, 'Lino')
        self.assertEqual(materiales[0].cantidad, 40.0)
        self.assertTrue(materiales[0].disponible)
        self.assertEqual(materiales[0].get_unidad_medida_display(), 'Metro')
