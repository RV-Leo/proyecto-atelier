from django.contrib import admin

from .models import ActividadAgente, EventoAuditoria


class HistorialSoloLecturaAdmin(admin.ModelAdmin):
    """Expone trazas para consulta y evita alterarlas desde Django Admin."""

    date_hierarchy = 'creada'
    list_per_page = 50

    def has_add_permission(self, request):
        return False

    def has_change_permission(self, request, obj=None):
        return False

    def has_delete_permission(self, request, obj=None):
        return False


@admin.register(EventoAuditoria)
class EventoAuditoriaAdmin(HistorialSoloLecturaAdmin):
    list_display = ('creada', 'actor', 'accion', 'modelo', 'objeto', 'ip')
    list_filter = ('accion', 'aplicacion', 'creada')
    search_fields = ('actor__username', 'objeto', 'modelo', 'objeto_id')


@admin.register(ActividadAgente)
class ActividadAgenteAdmin(HistorialSoloLecturaAdmin):
    list_display = ('creada', 'agente', 'estado', 'usuario')
    list_filter = ('estado', 'agente', 'creada')
    search_fields = ('agente', 'usuario__username')
