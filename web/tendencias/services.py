"""Casos de uso de consulta y filtrado de tendencias."""

from .repositories import TendenciasRepository


class TendenciasService:
    def __init__(self, repository=None):
        self.repository = repository or TendenciasRepository()

    def lista(self, filtros):
        from catalogo.api_cliente import ApiNoDisponible

        try:
            tendencias = self.repository.buscar(filtros)
            error_api = ''
        except ApiNoDisponible as exc:
            tendencias = []
            error_api = str(exc)
        q, tipo, temporada = filtros.get('q', ''), filtros.get('tipo', ''), filtros.get('temporada', '')
        return {
            'tendencias': tendencias,
            'tipos': self.repository.tipos(),
            'temporadas': sorted({t.temporada for t in tendencias if t.temporada}),
            'filtros': {'q': q, 'tipo': tipo, 'temporada': temporada},
            'error_api': error_api,
        }
