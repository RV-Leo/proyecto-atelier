"""Configuración de Django Admin para cuentas (perfil, colecciones, favoritos).

Los favoritos y las colecciones guardan slugs de la API: el catálogo no está
en esta base de datos y el admin solo muestra esos identificadores.
"""

from django.contrib import admin

from .models import Coleccion, Favorito, Perfil


@admin.register(Perfil)
class PerfilAdmin(admin.ModelAdmin):
    list_display = ['usuario', 'nombre_artistico', 'ciudad', 'acepta_comunicaciones']
    search_fields = ['usuario__username', 'usuario__email', 'nombre_artistico', 'ciudad']
    list_filter = ['acepta_comunicaciones', 'ciudad']


@admin.register(Coleccion)
class ColeccionAdmin(admin.ModelAdmin):
    list_display = ['nombre', 'usuario', 'es_recomendada', 'cantidad_productos', 'creada']
    list_filter = ['es_recomendada', 'creada']
    search_fields = ['nombre', 'descripcion', 'usuario__username']
    list_editable = ['es_recomendada']
    readonly_fields = ['productos_slugs']

    @admin.display(description='Productos')
    def cantidad_productos(self, objeto):
        return len(objeto.productos_slugs)


@admin.register(Favorito)
class FavoritoAdmin(admin.ModelAdmin):
    list_display = ['usuario', 'producto_slug', 'creada']
    search_fields = ['usuario__username', 'producto_slug']
    list_filter = ['creada']
