"""Registros de auditoría y actividad de IA propios de ATELIER."""

from django.conf import settings
from django.db import models


class EventoAuditoria(models.Model):
    """Cambio realizado desde el panel propio de administración."""

    class Accion(models.TextChoices):
        CREAR = 'crear', 'Creación'
        ACTUALIZAR = 'actualizar', 'Actualización'
        ELIMINAR = 'eliminar', 'Eliminación'

    actor = models.ForeignKey(
        settings.AUTH_USER_MODEL, verbose_name='administrador',
        on_delete=models.SET_NULL, null=True, blank=True,
        related_name='eventos_auditoria',
    )
    accion = models.CharField('acción', max_length=12, choices=Accion.choices)
    aplicacion = models.CharField('módulo', max_length=80)
    modelo = models.CharField('tipo de registro', max_length=100)
    objeto_id = models.CharField('identificador', max_length=80)
    objeto = models.CharField('registro', max_length=240)
    cambios = models.JSONField('campos modificados', default=list, blank=True)
    ip = models.GenericIPAddressField('dirección IP', null=True, blank=True)
    creada = models.DateTimeField('fecha', auto_now_add=True, db_index=True)

    class Meta:
        verbose_name = 'evento de auditoría'
        verbose_name_plural = 'eventos de auditoría'
        ordering = ['-creada']

    def __str__(self):
        return f'{self.get_accion_display()}: {self.objeto}'


class ActividadAgente(models.Model):
    """Notificación de una intervención de un agente del backend de IA."""

    class Estado(models.TextChoices):
        COMPLETADO = 'completado', 'Atendida'
        FUERA_DE_DOMINIO = 'fuera_dominio', 'Fuera del alcance'

    agente = models.CharField('agente', max_length=100)
    estado = models.CharField(
        'resultado', max_length=20, choices=Estado.choices,
        default=Estado.COMPLETADO,
    )
    usuario = models.ForeignKey(
        settings.AUTH_USER_MODEL, verbose_name='cuenta relacionada',
        on_delete=models.SET_NULL, null=True, blank=True,
        related_name='actividades_agente',
    )
    creada = models.DateTimeField('fecha', auto_now_add=True, db_index=True)

    class Meta:
        verbose_name = 'actividad de agente'
        verbose_name_plural = 'actividades de agentes'
        ordering = ['-creada']

    def __str__(self):
        return f'{self.agente}: {self.get_estado_display()}'
