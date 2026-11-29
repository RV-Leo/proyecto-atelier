"""Pruebas del catálogo: modelos locales, vistas sobre la API y cliente HTTP."""

from unittest.mock import patch

import requests
from django.contrib.auth import get_user_model
from django.test import SimpleTestCase, TestCase
from django.urls import reverse

from . import api_cliente
from .api_cliente import ApiNoDisponible, Material, Pagina, Paginador, Prenda
from .models import Categoria, Material as MaterialLocal, Producto


class ModelosTests(TestCase):
    """Los modelos locales siguen existiendo para las tablas internas."""

    def setUp(self):
        self.categoria = Categoria.objects.create(nombre='Vestidos')

    def test_slug_automatico(self):
        producto = Producto.objects.create(
            nombre='Vestido de Prueba', descripcion='x', categoria=self.categoria, precio='10.00'
        )
        self.assertEqual(producto.slug, 'vestido-de-prueba')

    def test_estado_tendencia_nuevo_agotado(self):
        tendencia = Producto.objects.create(
            nombre='A', descripcion='x', categoria=self.categoria, precio='5.00',
            unidades=3, es_tendencia=True,
        )
        nuevo = Producto.objects.create(
            nombre='B', descripcion='x', categoria=self.categoria, precio='5.00',
            unidades=3, es_nuevo=True,
        )
        agotado = Producto.objects.create(
            nombre='C', descripcion='x', categoria=self.categoria, precio='5.00', unidades=0
        )
        self.assertEqual(tendencia.estado, 'tendencia')
        self.assertEqual(nuevo.estado, 'nuevo')
        self.assertEqual(agotado.estado, 'agotado')
        self.assertFalse(agotado.disponible)

    def test_estado_material(self):
        disponible = MaterialLocal.objects.create(nombre='Lino', categoria='Telas', cantidad=50, stock_minimo=10)
        bajo = MaterialLocal.objects.create(nombre='Seda', categoria='Telas', cantidad=5, stock_minimo=10)
        agotado = MaterialLocal.objects.create(nombre='Lana', categoria='Telas', cantidad=0, stock_minimo=10)
        self.assertEqual(disponible.estado, 'disponible')
        self.assertEqual(bajo.estado, 'bajo')
        self.assertEqual(agotado.estado, 'agotado')


# --- Ayudas para simular respuestas de la API ----------------------------


def _prenda(id, nombre, slug, tipo, estilo='', colores='', tela='', descripcion='', estado='ANALIZADA'):
    return Prenda(
        id=id, nombre=nombre, slug=slug, tipo=tipo, estilo=estilo,
        colores=colores, tela=tela, descripcion=descripcion, estado=estado,
    )


def _pagina(items, numero=1, total=None, total_paginas=1):
    total = len(items) if total is None else total
    return Pagina(
        object_list=items,
        number=numero,
        tamano=len(items),
        paginator=Paginador(count=total, num_pages=total_paginas),
        primera=numero <= 1,
        ultima=numero >= total_paginas,
    )


def _material(**cambios):
    datos = {
        'id': 1,
        'nombre': 'Lino',
        'tipo': 'Telas',
        'color': 'Natural',
        'unidad': 'METRO',
        'stock': 40.0,
        'stock_minimo': 10.0,
        'estado': 'DISPONIBLE',
        'proveedor': 'Proveedor Andino',
        'precio_unitario': 12.5,
    }
    datos.update(cambios)
    return Material(**datos)


class VistasTests(TestCase):
    """Las vistas leen el catálogo local que llena sincronizar_catalogo."""

    def setUp(self):
        self.categoria_vestidos = Categoria.objects.create(nombre='Vestidos')
        self.categoria_telas = Categoria.objects.create(nombre='Telas')
        Producto.objects.create(
            nombre='Vestido Largo', descripcion='fluido y ligero',
            categoria=self.categoria_vestidos, precio='10.00', unidades=4,
            tipo=Producto.Tipo.PRENDA, estilo='romántico', es_nuevo=True,
        )
        Producto.objects.create(
            nombre='Lino Natural', descripcion='fibra vegetal',
            categoria=self.categoria_telas, precio='8.00', unidades=2,
            tipo=Producto.Tipo.TELA, estilo='boho',
        )
        MaterialLocal.objects.create(
            nombre='Lino', categoria='Telas', cantidad=5, stock_minimo=10
        )

    def test_lista_responde(self):
        respuesta = self.client.get(reverse('catalogo:lista'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Vestido Largo')
        self.assertContains(respuesta, 'Lino Natural')
        self.assertContains(respuesta, '2 prendas')

    def test_busqueda_filtra_el_read_model(self):
        respuesta = self.client.get(reverse('catalogo:lista'), {'q': 'vegetal'})
        self.assertContains(respuesta, 'Lino Natural')
        self.assertNotContains(respuesta, 'Vestido Largo')

    def test_filtro_por_tipo_filtra_el_read_model(self):
        respuesta = self.client.get(reverse('catalogo:lista'), {'tipo': 'TELA'})
        self.assertContains(respuesta, 'Lino Natural')
        self.assertNotContains(respuesta, 'Vestido Largo')

    def test_el_formulario_ofrece_los_tipos(self):
        respuesta = self.client.get(reverse('catalogo:lista'))
        self.assertContains(respuesta, 'value="PRENDA"')
        self.assertContains(respuesta, 'value="TELA"')

    def test_paginacion(self):
        for indice in range(18):
            Producto.objects.create(
                nombre=f'Prenda {indice:02d}', descripcion='prenda de prueba',
                categoria=self.categoria_vestidos, precio='1.00',
            )
        respuesta = self.client.get(reverse('catalogo:lista'), {'pagina': '2'})
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.context['pagina'].number, 2)
        self.assertEqual(len(respuesta.context['pagina'].object_list), 8)

    def test_detalle_responde(self):
        respuesta = self.client.get(reverse('catalogo:detalle', args=['vestido-largo']))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Vestido Largo')
        self.assertContains(respuesta, 'fluido y ligero')

    def test_detalle_slug_inexistente(self):
        respuesta = self.client.get(reverse('catalogo:detalle', args=['no-existe']))
        self.assertEqual(respuesta.status_code, 404)

    def test_inventario_requiere_sesion(self):
        respuesta = self.client.get(reverse('catalogo:inventario'))
        self.assertEqual(respuesta.status_code, 302)
        self.assertIn(reverse('cuentas:acceder'), respuesta.url)

    def test_inventario_para_usuario_autenticado(self):
        get_user_model().objects.create_user('clienta', password='clave-segura-123')
        self.client.login(username='clienta', password='clave-segura-123')
        respuesta = self.client.get(reverse('catalogo:inventario'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Inventario de materiales')
        self.assertContains(respuesta, 'Lino')

    def test_inventario_filtra_stock_bajo(self):
        get_user_model().objects.create_user('clienta', password='clave-segura-123')
        self.client.login(username='clienta', password='clave-segura-123')
        respuesta = self.client.get(reverse('catalogo:inventario'), {'estado': 'bajo'})
        self.assertEqual(len(respuesta.context['materiales']), 1)
        self.assertContains(respuesta, 'Lino')


class ClienteApiTests(SimpleTestCase):
    """Contrato con la API: autenticación, mapeo y errores."""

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
            'pagina': 1, 'tamano': 1, 'total': 1, 'totalPaginas': 1,
            'primera': True, 'ultima': True,
        }

        materiales = api_cliente.listar_materiales(estado='disponible')

        self.assertEqual(get.call_args.kwargs['params']['estado'], 'DISPONIBLE')
        self.assertEqual(materiales[0].nombre, 'Lino')
        self.assertEqual(materiales[0].cantidad, 40.0)
        self.assertTrue(materiales[0].disponible)
        self.assertEqual(materiales[0].get_unidad_medida_display(), 'Metro')
