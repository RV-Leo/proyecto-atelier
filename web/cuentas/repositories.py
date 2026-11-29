"""Consultas y persistencia de cuentas, perfiles y colecciones.

Favoritos y colecciones guardan solo slugs de prendas; la prenda se resuelve
desde la API al mostrarla. Así Django conserva la auditoría local sin copiar
el catálogo de Supabase.
"""

from django.shortcuts import get_object_or_404

from catalogo import api_cliente
from disenador.models import PropuestaDiseno

from .models import Coleccion, Favorito, Perfil


class CuentasRepository:
    """Encapsula el acceso ORM usado por los casos de uso de cuentas."""

    def perfil(self, usuario):
        return Perfil.objects.filter(usuario=usuario).first()

    def crear_o_obtener_perfil(self, usuario):
        return Perfil.objects.get_or_create(usuario=usuario)

    def colecciones_usuario(self, usuario):
        return Coleccion.objects.filter(usuario=usuario).order_by('-creada')

    def propuestas_usuario(self, usuario):
        return PropuestaDiseno.objects.filter(usuario=usuario)

    def propuestas_recientes(self, usuario, limite=4):
        return self.propuestas_usuario(usuario)[:limite]

    def favoritas_usuario(self, usuario):
        return Favorito.objects.filter(usuario=usuario)

    def favoritos_con_producto(self, usuario, limite=None):
        favoritos = self.favoritas_usuario(usuario)
        return favoritos[:limite] if limite else favoritos

    def propuestas_favoritas(self, usuario, limite=None):
        propuestas = self.propuestas_usuario(usuario).filter(es_favorita=True)
        return propuestas[:limite] if limite else propuestas

    def productos_recomendados(self, limite=4):
        return api_cliente.listar_todas_prendas()[:limite]

    def tendencias_activas(self, limite=6):
        return api_cliente.listar_tendencias()[:limite]

    def favorito(self, usuario, slug):
        return Favorito.objects.get_or_create(usuario=usuario, producto_slug=slug)

    def eliminar_favorito(self, favorito):
        favorito.delete()

    def coleccion_por_slug(self, slug):
        return get_object_or_404(Coleccion, slug=slug)

    def coleccion_propia(self, usuario, slug):
        return get_object_or_404(Coleccion, slug=slug, usuario=usuario)

    def producto_por_slug(self, slug):
        producto = api_cliente.obtener_por_slug(slug)
        if producto is None:
            raise api_cliente.ApiNoDisponible('No existe la prenda %s en la API.' % slug)
        return producto

    def productos(self):
        return api_cliente.listar_todas_prendas()

    def colecciones_perfil(self, usuario):
        return usuario.colecciones.all()

    def guardar_coleccion(self, coleccion):
        coleccion.save()
        return coleccion

    def agregar_producto_a_coleccion(self, coleccion, producto):
        if producto.slug not in coleccion.productos_slugs:
            coleccion.productos_slugs.append(producto.slug)
            coleccion.save(update_fields=['productos_slugs'])

    def quitar_producto_de_coleccion(self, coleccion, producto):
        coleccion.productos_slugs = [slug for slug in coleccion.productos_slugs
                                     if slug != producto.slug]
        coleccion.save(update_fields=['productos_slugs'])

    def eliminar_coleccion(self, coleccion):
        coleccion.delete()
