"""Acceso a tendencias: se leen de la API, no de una tabla local."""

from catalogo import api_cliente


class TendenciasRepository:
    def activas(self):
        return [t for t in api_cliente.listar_tendencias() if t.activa]

    def temporadas(self):
        return sorted({t.temporada for t in self.activas() if t.temporada})

    def buscar(self, filtros):
        tendencias = self.activas()
        q = (filtros.get('q') or '').strip().lower()
        tipo = (filtros.get('tipo') or '').strip().upper()
        temporada = (filtros.get('temporada') or '').strip().lower()
        return [
            t for t in tendencias
            if (not q or q in t.nombre.lower() or q in t.descripcion.lower())
            and (not tipo or t.tipo == tipo)
            and (not temporada or temporada in t.temporada.lower())
        ]

    def tipos(self):
        return api_cliente.Tendencia.TIPOS
