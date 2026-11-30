"""Acceso a datos de cuenta relacionados con productos de Spring/Supabase."""

from . import api_cliente


class CatalogoRepository:
    """El catálogo ya no consulta tablas comerciales Django."""

    def es_favorito(self, usuario, producto):
        if not usuario or not usuario.is_authenticated:
            return False
        return api_cliente.obtener_dato_web(
            'favorito', usuario.get_username(), str(producto.pk)
        ) is not None
