"""Acceso a datos de tendencias."""

from catalogo import api_cliente
from .models import Tendencia


class TendenciasRepository:
    def activas(self):
        return api_cliente.listar_tendencias(solo_activas=True)

    def temporadas(self):
        return sorted({t.temporada for t in self.activas() if t.temporada})

    def buscar(self, filtros):
        tendencias = self.activas()
        q = (filtros.get('q') or '').casefold()
        if filtros.get('q'):
            tendencias = [t for t in tendencias if q in t.nombre.casefold()
                          or q in t.descripcion.casefold()]
        if filtros.get('tipo'):
            tendencias = [t for t in tendencias if t.tipo == filtros['tipo']]
        if filtros.get('temporada'):
            temporada = filtros['temporada'].casefold()
            tendencias = [t for t in tendencias if temporada in t.temporada.casefold()]
        return tendencias

    def tipos(self):
        return Tendencia.Tipo.choices
