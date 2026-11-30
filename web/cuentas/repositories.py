"""Consultas y persistencia de cuentas, perfiles y colecciones."""

from types import SimpleNamespace
from datetime import datetime, timezone
from uuid import uuid4
from django.contrib.auth import get_user_model
from django.http import Http404
from django.conf import settings
from django.utils.text import slugify

from catalogo import api_cliente
from disenador.repositories import DisenadorRepository


class CuentasRepository:
    """Django autentica; Spring/Supabase conserva el contenido del cliente."""

    def perfil(self, usuario):
        datos = api_cliente.obtener_dato_web('perfil', usuario.get_username(), 'principal')
        if datos is None:
            datos = self.guardar_perfil(usuario, {})
            return datos
        if datos.get('avatar'):
            from catalogo.storage_supabase import url_publica
            datos['avatar'] = SimpleNamespace(url=url_publica(datos['avatar']))
        return SimpleNamespace(usuario=usuario, **datos)

    def crear_o_obtener_perfil(self, usuario):
        perfil = self.perfil(usuario)
        return perfil, False

    def guardar_perfil(self, usuario, datos):
        propietario = usuario.get_username()
        actuales = api_cliente.obtener_dato_web('perfil', propietario, 'principal') or {}
        actuales.setdefault('nombre_artistico', '')
        actuales.setdefault('bio', '')
        actuales.setdefault('ciudad', '')
        actuales.setdefault('preferencias', '')
        actuales.setdefault('avatar', '')
        actuales.setdefault('acepta_comunicaciones', True)
        actuales.update(datos)
        imagen = actuales.get('avatar')
        if imagen:
            from catalogo.storage_supabase import url_publica
            actuales['avatar'] = SimpleNamespace(url=url_publica(str(imagen)))
        guardados = api_cliente.guardar_dato_web('perfil', propietario, 'principal', {
            k: v for k, v in actuales.items() if k != 'usuario' and not hasattr(v, 'url')
        })
        guardados['avatar'] = actuales.get('avatar')
        return SimpleNamespace(usuario=usuario, **guardados)

    def colecciones_usuario(self, usuario):
        return [self._coleccion(fila, usuario) for fila in
                api_cliente.listar_datos_web('coleccion', usuario.get_username())]

    def propuestas_usuario(self, usuario):
        return DisenadorRepository().propuestas_usuario(usuario)

    def propuestas_recientes(self, usuario, limite=4):
        return self.propuestas_usuario(usuario)[:limite]

    def favoritas_usuario(self, usuario):
        return api_cliente.listar_datos_web('favorito', usuario.get_username())

    def favoritos_con_producto(self, usuario, limite=None):
        favoritos = []
        for fila in self.favoritas_usuario(usuario):
            datos = fila.get('datos', {})
            producto = api_cliente.producto_catalogo_por_id(datos.get('producto_id'))
            if producto:
                favoritos.append(SimpleNamespace(producto=producto, creada=datos.get('creada')))
        return favoritos[:limite] if limite else favoritos

    def propuestas_favoritas(self, usuario, limite=None):
        propuestas = [p for p in self.propuestas_usuario(usuario) if p.es_favorita]
        return propuestas[:limite] if limite else propuestas

    def productos_recomendados(self, limite=4):
        productos = api_cliente.listar_productos_catalogo(pagina=1, tamano=100).object_list
        destacados = [producto for producto in productos if producto.es_destacado]
        return (destacados or productos)[:limite]

    def tendencias_activas(self, limite=6):
        return api_cliente.listar_tendencias()[:limite]

    def favorito(self, usuario, producto):
        propietario = usuario.get_username()
        clave = str(producto.pk)
        existente = api_cliente.obtener_dato_web('favorito', propietario, clave)
        if existente is not None:
            return SimpleNamespace(producto=producto, clave=clave, propietario=propietario), False
        api_cliente.guardar_dato_web('favorito', propietario, clave, {
            'producto_id': producto.pk,
            'creada': datetime.now(timezone.utc).isoformat(),
        })
        return SimpleNamespace(producto=producto, clave=clave, propietario=propietario), True

    def eliminar_favorito(self, favorito):
        api_cliente.eliminar_dato_web('favorito', favorito.propietario, favorito.clave)

    def coleccion_por_slug(self, slug):
        for fila in api_cliente.listar_datos_web('coleccion'):
            if fila.get('datos', {}).get('slug') == slug:
                owner = fila.get('propietario')
                usuario = get_user_model().objects.filter(username=owner).first() if owner else None
                return self._coleccion(fila, usuario)
        raise Http404('Colección no encontrada.')

    def coleccion_propia(self, usuario, slug):
        for coleccion in self.colecciones_usuario(usuario):
            if coleccion.slug == slug:
                return coleccion
        raise Http404('Colección no encontrada.')

    def producto_por_id(self, producto_id):
        producto = api_cliente.producto_catalogo_por_id(producto_id)
        if producto is None:
            raise Http404('Producto no encontrado.')
        return producto

    def productos(self):
        return api_cliente.listar_productos_catalogo(pagina=1, tamano=100).object_list

    def colecciones_perfil(self, usuario):
        return self.colecciones_usuario(usuario)

    def colecciones_todas(self):
        resultado = []
        for fila in api_cliente.listar_datos_web('coleccion'):
            owner = fila.get('propietario')
            usuario = get_user_model().objects.filter(username=owner).first() if owner else None
            resultado.append(self._coleccion(fila, usuario))
        return resultado

    def colecciones_recomendadas(self, limite=4):
        return [c for c in self.colecciones_todas() if c.es_recomendada][:limite]

    def guardar_coleccion(self, usuario, datos):
        datos = dict(datos)
        datos['slug'] = datos.get('slug') or slugify(datos.get('nombre', '')) or uuid4().hex[:10]
        datos.setdefault('productos_ids', [])
        datos.setdefault('es_recomendada', False)
        datos.setdefault('creada', datetime.now(timezone.utc).isoformat())
        api_cliente.guardar_dato_web('coleccion', usuario.get_username(), datos['slug'], datos)
        return self._coleccion({'clave': datos['slug'], 'datos': datos}, usuario)

    def agregar_producto_a_coleccion(self, coleccion, producto):
        self._cambiar_producto(coleccion, producto, agregar=True)

    def quitar_producto_de_coleccion(self, coleccion, producto):
        self._cambiar_producto(coleccion, producto, agregar=False)

    def eliminar_coleccion(self, coleccion):
        api_cliente.eliminar_dato_web('coleccion', coleccion.usuario.get_username(), coleccion.slug)

    def _cambiar_producto(self, coleccion, producto, agregar):
        owner = coleccion.usuario.get_username()
        datos = api_cliente.obtener_dato_web('coleccion', owner, coleccion.slug) or {}
        ids = set(int(i) for i in datos.get('productos_ids', []))
        if agregar:
            ids.add(int(producto.pk))
        else:
            ids.discard(int(producto.pk))
        datos['productos_ids'] = sorted(ids)
        api_cliente.guardar_dato_web('coleccion', owner, coleccion.slug, datos)
        actualizado = self._coleccion({'clave': coleccion.slug, 'datos': datos}, coleccion.usuario)
        coleccion.productos = actualizado.productos

    def _coleccion(self, fila, usuario):
        datos = fila.get('datos', {})
        productos = [self.producto_por_id(i) for i in datos.get('productos_ids', [])]
        ruta = datos.get('imagen')
        if ruta:
            from catalogo.storage_supabase import url_publica
            imagen = SimpleNamespace(url=url_publica(ruta))
        else:
            imagen = None
        creada = datos.get('creada') or fila.get('creadoEn')
        if isinstance(creada, str):
            creada = datetime.fromisoformat(creada.replace('Z', '+00:00'))
        coleccion = SimpleNamespace(
            pk=fila.get('clave', datos.get('slug', '')),
            slug=datos.get('slug', fila.get('clave', '')),
            nombre=datos.get('nombre', ''), descripcion=datos.get('descripcion', ''),
            usuario=usuario, productos=_ListaRelacion(productos),
            es_recomendada=bool(datos.get('es_recomendada', False)),
            imagen=imagen, creada=creada,
        )
        return coleccion


class _ListaRelacion:
    def __init__(self, datos): self.datos = datos
    def all(self): return self.datos
    def count(self): return len(self.datos)
    def __bool__(self): return bool(self.datos)
