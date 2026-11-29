"""Rutas del módulo de informes y estadísticas."""

from django.urls import path

from . import views

app_name = 'informes'

urlpatterns = [
    path('descargar/', views.descargar_informes, name='descargar'),
    path('', views.informes, name='informes'),
]
