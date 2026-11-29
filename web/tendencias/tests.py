"""Pruebas del módulo de tendencias leído desde la API."""

from django.test import TestCase
from django.urls import reverse

from catalogo.fakes_api import api_caida, api_simulada, tendencia


class TendenciasTests(TestCase):
    def setUp(self):
        self.color = tendencia(
            id=1, titulo='Azul marino profundo', colores='#102238', estilo=''
        )
        self.estilo = tendencia(
            id=2, titulo='Minimalismo sobrio', colores='', estilo='minimalismo', tela=''
        )
        self.enterContext(api_simulada(tendencias=[self.color, self.estilo]))

    def test_lista_responde_con_datos_de_la_api(self):
        respuesta = self.client.get(reverse('tendencias:lista'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'Azul marino profundo')
        self.assertContains(respuesta, 'Minimalismo sobrio')

    def test_filtro_por_tipo(self):
        respuesta = self.client.get(reverse('tendencias:lista'), {'tipo': 'ESTILO'})
        self.assertContains(respuesta, 'Minimalismo sobrio')
        self.assertNotContains(respuesta, 'Azul marino profundo')

    def test_busqueda_por_nombre(self):
        respuesta = self.client.get(reverse('tendencias:lista'), {'q': 'marino'})
        self.assertContains(respuesta, 'Azul marino profundo')
        self.assertNotContains(respuesta, 'Minimalismo sobrio')

    def test_api_caida_muestra_aviso(self):
        with api_caida('Backend sin conexión'):
            respuesta = self.client.get(reverse('tendencias:lista'))
        self.assertEqual(respuesta.status_code, 200)
        self.assertContains(respuesta, 'No se pudieron cargar las tendencias')
