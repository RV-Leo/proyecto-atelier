"""Rutas del panel administrativo personalizado de ATELIER."""

from django.urls import path

from . import panel, panel_gestion

app_name = 'panel'

urlpatterns = [
    path('', panel.inicio, name='inicio'),
    path('usuarios/', panel.usuarios, name='usuarios'),
    path('gestion/<slug:recurso>/', panel_gestion.lista, name='gestion'),
    path('gestion/<slug:recurso>/nuevo/', panel_gestion.formulario, name='gestion_nuevo'),
    path('gestion/<slug:recurso>/<str:pk>/editar/', panel_gestion.formulario, name='gestion_editar'),
    path('gestion/<slug:recurso>/<str:pk>/eliminar/', panel_gestion.eliminar, name='gestion_eliminar'),
]
