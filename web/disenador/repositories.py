"""Persistencia de conversaciones y diseños en la API Spring/Supabase.

Las cuentas siguen perteneciendo a Django; este repositorio solo almacena los
datos de trabajo del cliente mediante la API de servicio.
"""

from datetime import datetime, timezone
from types import SimpleNamespace

from django.conf import settings
from django.core.files.base import ContentFile
from django.http import Http404

from catalogo import api_cliente


def _fecha(valor):
    if isinstance(valor, datetime):
        return valor
    if valor:
        try:
            return datetime.fromisoformat(str(valor).replace('Z', '+00:00'))
        except ValueError:
            pass
    return datetime.now(timezone.utc)


class _Relacion:
    def __init__(self, getter):
        self.getter = getter

    def all(self):
        return self.getter()

    def order_by(self, campo):
        elementos = self.getter()
        ordenados = sorted(
            elementos,
            key=lambda x: getattr(x, campo.lstrip('-'), None),
            reverse=campo.startswith('-'),
        )
        return _ListaRelacion(ordenados)

    def first(self):
        items = self.getter()
        return items[0] if items else None

    def count(self):
        return len(self.getter())


class _ListaRelacion(list):
    """Lista ordenada que conserva el método ``first`` de un QuerySet."""

    def first(self):
        return self[0] if self else None


class _Imagen:
    def __init__(self, nombre=''):
        self.name = nombre or ''
        if self.name:
            from catalogo.storage_supabase import url_publica
            self.url = url_publica(self.name)
        else:
            self.url = ''

    def __bool__(self):
        return bool(self.name)

    def open(self, modo='rb'):
        if self.name.startswith(('http://', 'https://')):
            import requests
            from io import BytesIO
            respuesta = requests.get(self.name, timeout=30)
            respuesta.raise_for_status()
            return BytesIO(respuesta.content)
        from django.core.files.storage import default_storage
        return default_storage.open(self.name, modo)


class DisenadorRepository:
    """CRUD de conversación, mensajes y diseños en atelier_web_dato."""

    RECURSOS = ('conversacion', 'mensaje', 'diseno')

    def _filas(self, recurso, usuario):
        return api_cliente.listar_datos_web(recurso, usuario.get_username())

    def _registro(self, recurso, usuario, clave):
        fila = api_cliente.obtener_dato_web(recurso, usuario.get_username(), str(clave))
        if fila is None:
            return None
        return fila

    def _siguiente_id(self, recurso, usuario):
        mayor = 0
        for fila in self._filas(recurso, usuario):
            try:
                mayor = max(mayor, int(fila.get('clave', 0)))
            except (TypeError, ValueError):
                mayor = max(mayor, int(fila.get('datos', {}).get('django_id') or 0))
        return mayor + 1

    def _conversacion(self, fila, usuario):
        datos = fila.get('datos', {})
        id_django = datos.get('django_id')
        try:
            pk = int(fila.get('clave'))
        except (TypeError, ValueError):
            pk = int(id_django or 0)
        obj = SimpleNamespace(
            pk=pk, id=pk, usuario=usuario, usuario_id=usuario.pk,
            titulo=datos.get('titulo', ''), creada=_fecha(datos.get('creada')),
            actualizada=_fecha(datos.get('actualizada') or fila.get('actualizadoEn')),
        )
        obj.mensajes = _Relacion(lambda: self._mensajes(obj, usuario))
        obj.propuestas = _Relacion(lambda: self._propuestas(obj, usuario))
        return obj

    def _mensajes(self, conversacion, usuario):
        filas = self._filas('mensaje', usuario)
        items = []
        claves_conv = {str(conversacion.pk), f'legado-{conversacion.pk}'}
        for fila in filas:
            datos = fila.get('datos', {})
            if str(datos.get('conversacion_id')) not in claves_conv:
                continue
            try:
                pk = int(fila.get('clave'))
            except (TypeError, ValueError):
                pk = int(datos.get('django_id') or 0)
            items.append(SimpleNamespace(
                pk=pk, id=pk, conversacion=conversacion,
                conversacion_id=conversacion.pk, rol=datos.get('rol', 'usuario'),
                texto=datos.get('texto', ''), creada=_fecha(datos.get('creada')),
                _clave=fila.get('clave'), _propietario=usuario.get_username(),
            ))
        return sorted(items, key=lambda x: (x.creada, x.pk))

    def _propuestas(self, conversacion, usuario):
        return [p for p in self.propuestas_usuario(usuario)
                if p.conversacion_id == conversacion.pk]

    def conversacion_usuario(self, usuario, pk):
        for fila in self._filas('conversacion', usuario):
            conv = self._conversacion(fila, usuario)
            if str(conv.pk) == str(pk):
                return conv
        raise Http404('Conversación no encontrada.')

    def ultima_conversacion(self, usuario):
        filas = self._filas('conversacion', usuario)
        filas.sort(key=lambda f: _fecha(f.get('datos', {}).get('actualizada') or f.get('actualizadoEn')), reverse=True)
        return self._conversacion(filas[0], usuario) if filas else None

    def conversaciones_usuario(self, usuario):
        """Devuelve las conversaciones del usuario con una vista previa reciente."""
        filas = self._filas('conversacion', usuario)
        mensajes = self._filas('mensaje', usuario)
        ultimos = {}
        for fila in mensajes:
            datos = fila.get('datos', {})
            clave_conv = str(datos.get('conversacion_id') or '').replace('legado-', '')
            if not clave_conv:
                continue
            fecha = _fecha(datos.get('creada') or fila.get('actualizadoEn'))
            if clave_conv not in ultimos or fecha > ultimos[clave_conv][0]:
                ultimos[clave_conv] = (fecha, datos.get('texto', ''))

        conversaciones = []
        for fila in filas:
            conversacion = self._conversacion(fila, usuario)
            ultimo = ultimos.get(str(conversacion.pk))
            conversacion.vista_previa = (ultimo[1] if ultimo else conversacion.titulo)[:110]
            conversaciones.append(conversacion)
        return sorted(conversaciones, key=lambda item: item.actualizada, reverse=True)

    def propuestas_conversacion(self, conversacion):
        return conversacion.propuestas.all()

    def crear_conversacion(self, usuario, titulo):
        pk = self._siguiente_id('conversacion', usuario)
        ahora = datetime.now(timezone.utc).isoformat()
        datos = {'titulo': titulo, 'creada': ahora, 'actualizada': ahora, 'django_id': pk}
        api_cliente.guardar_dato_web('conversacion', usuario.get_username(), str(pk), datos)
        return self._conversacion({'clave': str(pk), 'datos': datos}, usuario)

    def crear_mensaje(self, conversacion, rol, texto):
        usuario = conversacion.usuario
        pk = self._siguiente_id('mensaje', usuario)
        ahora = datetime.now(timezone.utc).isoformat()
        datos = {'conversacion_id': str(conversacion.pk), 'rol': rol, 'texto': texto,
                 'creada': ahora, 'django_id': pk}
        api_cliente.guardar_dato_web('mensaje', usuario.get_username(), str(pk), datos)
        datos_conv = api_cliente.obtener_dato_web('conversacion', usuario.get_username(), str(conversacion.pk)) or {}
        datos_conv['actualizada'] = ahora
        api_cliente.guardar_dato_web('conversacion', usuario.get_username(), str(conversacion.pk), datos_conv)
        return self._mensajes(conversacion, usuario)[-1]

    def mensaje_usuario(self, usuario, pk):
        for fila in self._filas('mensaje', usuario):
            datos = fila.get('datos', {})
            try:
                id_actual = int(fila.get('clave'))
            except (TypeError, ValueError):
                id_actual = int(datos.get('django_id') or 0)
            if id_actual == int(pk) and datos.get('rol') == 'usuario':
                conv_id = str(datos.get('conversacion_id', '')).replace('legado-', '')
                conv = self.conversacion_usuario(usuario, conv_id)
                return SimpleNamespace(pk=id_actual, id=id_actual, rol='usuario',
                    texto=datos.get('texto', ''), creada=_fecha(datos.get('creada')),
                    conversacion=conv, conversacion_id=conv.pk, _clave=fila.get('clave'),
                    _propietario=usuario.get_username())
        raise Http404('Mensaje no encontrado.')

    def mensajes_recientes(self, conversacion, limite=19):
        return conversacion.mensajes.order_by('-creada')[:limite][::-1]

    def crear_propuesta(self, **datos):
        usuario = datos['usuario']
        pk = self._siguiente_id('diseno', usuario)
        imagen = datos.get('imagen')
        ruta = ''
        if imagen:
            nombre = getattr(imagen, 'name', '') or f'disenos/{usuario.get_username()}-{pk}.png'
            if hasattr(imagen, 'read'):
                from catalogo.storage_supabase import subir_imagen
                ruta = subir_imagen(imagen, f'disenos/{usuario.get_username()}', nombre)
            else:
                ruta = str(nombre)
        conversacion = datos.get('conversacion')
        creada = datetime.now(timezone.utc).isoformat()
        registro = {
            'django_id': pk, 'conversacion_id': conversacion.pk if conversacion else None,
            'prompt': datos.get('prompt', ''), 'tipo_prenda': datos.get('tipo_prenda', ''),
            'estilo': datos.get('estilo', ''), 'temporada': datos.get('temporada', ''),
            'calidad': datos.get('calidad', ''), 'paleta': datos.get('paleta', ''),
            'resultado_resumen': datos.get('resultado_resumen', ''), 'imagen': ruta,
            'es_favorita': bool(datos.get('es_favorita', False)),
            'es_demo': bool(datos.get('es_demo', False)), 'creada': creada,
        }
        api_cliente.guardar_dato_web('diseno', usuario.get_username(), str(pk), registro)
        return self._propuesta({'clave': str(pk), 'datos': registro}, usuario)

    def _propuesta(self, fila, usuario):
        d = fila.get('datos', {})
        try:
            pk = int(fila.get('clave'))
        except (TypeError, ValueError):
            pk = int(d.get('django_id') or 0)
        conv_id = d.get('conversacion_id')
        if isinstance(conv_id, str) and conv_id.startswith('legado-'):
            conv_id = conv_id[7:]
        return SimpleNamespace(
            pk=pk, id=pk, usuario=usuario, usuario_id=usuario.pk,
            conversacion_id=int(conv_id) if conv_id else None,
            conversacion=None, prompt=d.get('prompt', ''), tipo_prenda=d.get('tipo_prenda', ''),
            estilo=d.get('estilo', ''), temporada=d.get('temporada', ''), calidad=d.get('calidad', ''),
            paleta=d.get('paleta', ''), resultado_resumen=d.get('resultado_resumen', ''),
            imagen=_Imagen(d.get('imagen', '')), es_favorita=bool(d.get('es_favorita', False)),
            es_demo=bool(d.get('es_demo', False)), creada=_fecha(d.get('creada')),
            _clave=fila.get('clave'), _propietario=usuario.get_username(),
        )

    def propuesta_usuario(self, usuario, pk):
        for fila in self._filas('diseno', usuario):
            propuesta = self._propuesta(fila, usuario)
            if propuesta.pk == int(pk):
                return propuesta
        raise Http404('Diseño no encontrado.')

    def actualizar_estado_favorita(self, propuesta, valor):
        fila = api_cliente.obtener_dato_web('diseno', propuesta._propietario, propuesta._clave) or {}
        fila['es_favorita'] = bool(valor)
        api_cliente.guardar_dato_web('diseno', propuesta._propietario, propuesta._clave, fila)

    def propuestas_usuario(self, usuario):
        filas = self._filas('diseno', usuario)
        return sorted([self._propuesta(f, usuario) for f in filas], key=lambda p: p.creada, reverse=True)

    def propuestas_todas(self):
        propuestas = []
        for fila in api_cliente.listar_datos_web('diseno'):
            username = fila.get('propietario')
            if not username:
                continue
            from django.contrib.auth import get_user_model
            usuario = get_user_model().objects.filter(username=username).first()
            if usuario:
                propuestas.append(self._propuesta(fila, usuario))
        return sorted(propuestas, key=lambda p: p.creada, reverse=True)

    def eliminar_mensajes_despues(self, conversacion, mensaje):
        for item in conversacion.mensajes.all():
            if item.pk > mensaje.pk:
                api_cliente.eliminar_dato_web('mensaje', item._propietario, item._clave)

    def editar_mensaje(self, mensaje, texto):
        datos = api_cliente.obtener_dato_web('mensaje', mensaje._propietario, mensaje._clave) or {}
        datos['texto'] = texto
        api_cliente.guardar_dato_web('mensaje', mensaje._propietario, mensaje._clave, datos)

    def desvincular_disenos_desde(self, conversacion, mensaje):
        for propuesta in conversacion.propuestas.all():
            if propuesta.creada >= mensaje.creada:
                datos = api_cliente.obtener_dato_web('diseno', propuesta._propietario, propuesta._clave) or {}
                datos['conversacion_id'] = None
                api_cliente.guardar_dato_web('diseno', propuesta._propietario, propuesta._clave, datos)
