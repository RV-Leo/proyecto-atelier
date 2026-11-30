"""Copia los datos de cliente existentes desde Django a Spring/Supabase.

Se puede ejecutar varias veces: cada registro conserva una clave estable.
Ejecutar después de iniciar la API con la migración V7 aplicada.
"""

from django.core.management.base import BaseCommand, CommandError

from catalogo import api_cliente
from cuentas.models import Coleccion, Favorito, Perfil
from core.models import ActividadAgente, EventoAuditoria
from disenador.models import Conversacion, Mensaje, PropuestaDiseno


class Command(BaseCommand):
    help = 'Migra perfiles, colecciones, favoritos, auditoría y agentes a la API Spring.'

    def handle(self, *args, **options):
        try:
            api_cliente.comprobar_api_datos_web()
        except api_cliente.ApiNoDisponible as exc:
            raise CommandError('La API Spring no está disponible o no tiene la migración V7.') from exc

        cantidades = {'perfil': 0, 'coleccion': 0, 'favorito': 0,
                      'auditoria': 0, 'actividad_agente': 0,
                      'conversacion': 0, 'mensaje': 0, 'diseno': 0}
        self.existentes = set()
        for recurso in cantidades:
            for fila in api_cliente.listar_datos_web(recurso):
                if fila.get('propietario') is not None:
                    self.existentes.add((recurso, fila['propietario'], fila['clave']))
        for perfil in Perfil.objects.select_related('usuario').iterator():
            owner = perfil.usuario.get_username()
            self._guardar('perfil', owner, 'principal', {
                'nombre_artistico': perfil.nombre_artistico, 'bio': perfil.bio,
                'ciudad': perfil.ciudad, 'preferencias': perfil.preferencias,
                'avatar': perfil.avatar.name if perfil.avatar else '',
                'acepta_comunicaciones': perfil.acepta_comunicaciones,
            })
            cantidades['perfil'] += 1

        for coleccion in Coleccion.objects.select_related('usuario').prefetch_related('productos').iterator(chunk_size=100):
            owner = coleccion.usuario.get_username() if coleccion.usuario_id else 'administracion'
            producto_ids = []
            for producto in coleccion.productos.all():
                remoto = api_cliente.producto_catalogo_por_slug(producto.slug)
                if remoto:
                    producto_ids.append(remoto.id)
            self._guardar('coleccion', owner, coleccion.slug, {
                'slug': coleccion.slug, 'nombre': coleccion.nombre,
                'descripcion': coleccion.descripcion, 'productos_ids': producto_ids,
                'es_recomendada': coleccion.es_recomendada,
                'imagen': coleccion.imagen.name if coleccion.imagen else '',
                'creada': coleccion.creada.isoformat(),
            })
            cantidades['coleccion'] += 1

        for favorito in Favorito.objects.select_related('usuario', 'producto').iterator(chunk_size=200):
            remoto = api_cliente.producto_catalogo_por_slug(favorito.producto.slug)
            if not remoto:
                continue
            self._guardar('favorito', favorito.usuario.get_username(), str(remoto.id), {
                'producto_id': remoto.id, 'creada': favorito.creada.isoformat(),
            })
            cantidades['favorito'] += 1

        for evento in EventoAuditoria.objects.select_related('actor').iterator():
            self._guardar('auditoria', 'administracion', 'legado-%s' % evento.pk, {
                'actor': evento.actor.get_username() if evento.actor_id else 'Cuenta eliminada',
                'accion': evento.accion, 'aplicacion': evento.aplicacion,
                'modelo': evento.modelo, 'objeto_id': evento.objeto_id,
                'objeto': evento.objeto, 'cambios': evento.cambios,
                'ip': evento.ip, 'creada': evento.creada.isoformat(),
            })
            cantidades['auditoria'] += 1

        for actividad in ActividadAgente.objects.select_related('usuario').iterator():
            usuario = actividad.usuario.get_username() if actividad.usuario_id else None
            self._guardar('actividad_agente', usuario or 'visitante', 'legado-%s' % actividad.pk, {
                'agente': actividad.agente, 'estado': actividad.estado,
                'usuario': usuario, 'creada': actividad.creada.isoformat(),
            })
            cantidades['actividad_agente'] += 1

        for conversacion in Conversacion.objects.select_related('usuario').iterator(chunk_size=200):
            owner = conversacion.usuario.get_username()
            clave = 'legado-%s' % conversacion.pk
            self._guardar('conversacion', owner, clave, {
                'titulo': conversacion.titulo, 'creada': conversacion.creada.isoformat(),
                'actualizada': conversacion.actualizada.isoformat(),
                'django_id': conversacion.pk,
            })
            cantidades['conversacion'] += 1

        for mensaje in Mensaje.objects.select_related('conversacion__usuario').iterator(chunk_size=200):
            owner = mensaje.conversacion.usuario.get_username()
            clave = 'legado-%s-%s' % (mensaje.conversacion_id, mensaje.pk)
            self._guardar('mensaje', owner, clave, {
                'conversacion_id': 'legado-%s' % mensaje.conversacion_id,
                'rol': mensaje.rol, 'texto': mensaje.texto,
                'creada': mensaje.creada.isoformat(), 'django_id': mensaje.pk,
            })
            cantidades['mensaje'] += 1

        for diseno in PropuestaDiseno.objects.select_related('usuario').iterator(chunk_size=200):
            owner = diseno.usuario.get_username()
            self._guardar('diseno', owner, 'legado-%s' % diseno.pk, {
                'prompt': diseno.prompt, 'tipo_prenda': diseno.tipo_prenda,
                'estilo': diseno.estilo, 'temporada': diseno.temporada,
                'calidad': diseno.calidad, 'paleta': diseno.paleta,
                'resultado_resumen': diseno.resultado_resumen,
                'imagen': diseno.imagen.name if diseno.imagen else '',
                'es_favorita': diseno.es_favorita, 'es_demo': diseno.es_demo,
                'conversacion_id': diseno.conversacion_id,
                'creada': diseno.creada.isoformat(), 'django_id': diseno.pk,
            })
            cantidades['diseno'] += 1

        resumen = ', '.join('%s: %s' % (recurso, total) for recurso, total in cantidades.items())
        self.stdout.write(self.style.SUCCESS('Migración idempotente completada (%s).' % resumen))

    def _guardar(self, recurso, owner, clave, datos):
        identificador = (recurso, owner, str(clave))
        if identificador in self.existentes:
            return
        api_cliente.guardar_dato_web(recurso, owner, clave, datos)
        self.existentes.add(identificador)
