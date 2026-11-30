"""Adaptadores de administración para que los registros de negocio vivan en Spring."""

from types import SimpleNamespace

from catalogo import api_cliente


def _pagina_productos():
    pagina = 1
    resultados = []
    while pagina <= 30:
        datos = api_cliente.listar_productos_catalogo(pagina=pagina, tamano=100)
        resultados.extend(datos.object_list)
        if pagina >= datos.paginator.num_pages:
            break
        pagina += 1
    return resultados


def listar(recurso):
    if recurso == 'productos':
        return _pagina_productos()
    if recurso == 'categorias':
        return api_cliente.listar_categorias_catalogo()
    if recurso == 'materiales':
        return api_cliente.listar_materiales()
    if recurso == 'tendencias':
        return api_cliente.listar_tendencias()
    if recurso == 'colecciones':
        return [_coleccion(fila) for fila in api_cliente.listar_datos_web('coleccion')]
    if recurso == 'propuestas':
        from disenador.repositories import DisenadorRepository
        return DisenadorRepository().propuestas_todas()
    return []


def _coleccion(fila):
    datos = fila.get('datos', {})
    return SimpleNamespace(
        pk='%s::%s' % (fila.get('propietario', ''), fila.get('clave', '')),
        id=fila.get('clave', ''), slug=datos.get('slug', fila.get('clave', '')),
        nombre=datos.get('nombre', ''), descripcion=datos.get('descripcion', ''),
        usuario=SimpleNamespace(get_username=lambda: fila.get('propietario', ''))
        if fila.get('propietario') else None,
        propietario=fila.get('propietario', ''), imagen=datos.get('imagen', ''),
        productos_count=len(datos.get('productos_ids', [])),
        es_recomendada=bool(datos.get('es_recomendada', False)), datos=datos,
    )


def buscar(recurso, pk):
    if recurso == 'productos':
        return api_cliente.producto_catalogo_por_id(int(pk))
    if recurso == 'categorias':
        return next((x for x in listar(recurso) if str(x.id) == str(pk)), None)
    if recurso == 'materiales':
        return next((x for x in listar(recurso) if str(x.id) == str(pk)), None)
    if recurso == 'tendencias':
        return next((x for x in listar(recurso) if str(x.id) == str(pk)), None)
    if recurso == 'colecciones':
        propietario, clave = str(pk).split('::', 1)
        datos = api_cliente.obtener_dato_web('coleccion', propietario, clave)
        return _coleccion({'propietario': propietario, 'clave': clave, 'datos': datos}) if datos is not None else None
    return None


def inicial(recurso, objeto):
    if recurso == 'productos':
        return {
            'nombre': objeto.nombre, 'slug': objeto.slug, 'descripcion': objeto.descripcion,
            'tipo': objeto.tipo, 'categoria_id': str(objeto.categoria.id), 'estilo': objeto.estilo,
            'temporada': objeto.temporada, 'color': objeto.color, 'composicion': objeto.composicion,
            'precio': objeto.precio, 'unidades': objeto.unidades,
            'imagen': objeto.imagen.url if objeto.imagen else '',
            'es_destacado': objeto.es_destacado, 'es_tendencia': objeto.es_tendencia,
            'es_nuevo': objeto.es_nuevo,
        }
    if recurso == 'categorias':
        return {k: getattr(objeto, k) for k in ('nombre', 'slug', 'descripcion', 'orden')}
    if recurso == 'materiales':
        return {'nombre': objeto.nombre, 'slug': objeto.slug, 'tipo': objeto.tipo, 'color': objeto.color,
                'composicion': objeto.composicion, 'tipo_tela': objeto.acabado, 'ubicacion': objeto.ubicacion,
                'unidad': objeto.unidad.upper(), 'stock': objeto.stock,
                'stock_minimo': objeto.stock_minimo, 'proveedor': objeto.proveedor,
                'precio_unitario': objeto.precio_unitario, 'activo': objeto.activo}
    if recurso == 'tendencias':
        return {'titulo': objeto.nombre, 'slug': objeto.slug, 'tipo': objeto.tipo,
                'temporada': objeto.temporada, 'color': objeto.color,
                'popularidad': objeto.popularidad, 'activa': objeto.activa,
                'orden': objeto.orden, 'region': objeto.region or 'GLOBAL',
                'fuente': objeto.fuente or 'OTRO', 'url_origen': objeto.url_origen,
                'imagen': objeto.imagen.url if objeto.imagen else '',
                'colores': objeto.color, 'estilo': objeto.estilo, 'tela': objeto.tela}
    if recurso == 'colecciones':
        data = objeto.datos
        return {'nombre': data.get('nombre', ''), 'slug': data.get('slug', objeto.slug),
                'descripcion': data.get('descripcion', ''), 'propietario': objeto.propietario,
                'imagen': data.get('imagen', ''),
                'productos_ids': ', '.join(str(x) for x in data.get('productos_ids', [])),
                'es_recomendada': bool(data.get('es_recomendada', False))}
    return {}


def guardar(recurso, datos, pk=None):
    datos = dict(datos)
    imagen = datos.pop('imagen', '') or ''
    if recurso == 'productos':
        cuerpo = {
            'nombre': datos['nombre'], 'slug': datos.get('slug') or None,
            'descripcion': datos['descripcion'], 'tipo': datos['tipo'],
            'categoriaId': int(datos['categoria_id']), 'estilo': datos.get('estilo', ''),
            'temporada': datos['temporada'], 'color': datos.get('color', ''),
            'composicion': datos.get('composicion', ''), 'precio': str(datos['precio']),
            'unidades': datos['unidades'], 'imagen': imagen,
            'esDestacado': datos.get('es_destacado', False),
            'esTendencia': datos.get('es_tendencia', False), 'esNuevo': datos.get('es_nuevo', False),
        }
        return (api_cliente.actualizar_producto_catalogo(int(pk), cuerpo) if pk
                else api_cliente.crear_producto_catalogo(cuerpo))
    if recurso == 'categorias':
        cuerpo = {'nombre': datos['nombre'], 'slug': datos.get('slug') or None,
                  'descripcion': datos.get('descripcion', ''), 'orden': datos.get('orden', 0)}
        return (api_cliente.actualizar_categoria_catalogo(int(pk), cuerpo) if pk
                else api_cliente.crear_categoria_catalogo(cuerpo))
    if recurso == 'materiales':
        cuerpo = {'nombre': datos['nombre'], 'tipo': datos['tipo'], 'color': datos.get('color', ''),
                  'slug': datos.get('slug') or None, 'composicion': datos.get('composicion', ''),
                  'tipoTela': datos.get('tipo_tela', ''), 'ubicacion': datos.get('ubicacion', ''),
                  'unidad': datos['unidad'], 'stock': str(datos['stock']),
                  'stockMinimo': str(datos['stock_minimo']), 'proveedor': datos.get('proveedor', ''),
                  'precioUnitario': str(datos.get('precio_unitario') or 0), 'activo': datos.get('activo', True)}
        return (api_cliente.actualizar_material(int(pk), cuerpo) if pk
                else api_cliente.crear_material(cuerpo))
    if recurso == 'tendencias':
        cuerpo = {'titulo': datos['titulo'], 'region': datos['region'],
                  'fuente': datos['fuente'], 'urlOrigen': datos['url_origen'],
                  'imagenUrl': imagen, 'colores': datos.get('colores', ''),
                  'estilo': datos.get('estilo', ''), 'tela': datos.get('tela', ''),
                  'slug': datos.get('slug') or None, 'tipo': datos.get('tipo', 'ESTILO'),
                  'temporada': datos.get('temporada', ''), 'color': datos.get('color', ''),
                  'popularidad': datos.get('popularidad', 0), 'activa': datos.get('activa', True),
                  'orden': datos.get('orden', 0)}
        return (api_cliente.actualizar_tendencia(int(pk), cuerpo) if pk
                else api_cliente.crear_tendencia(cuerpo))
    if recurso == 'colecciones':
        propietario = datos.get('propietario') or 'administracion'
        clave = str(pk).split('::', 1)[1] if pk else (datos.get('slug') or datos['nombre'].lower().replace(' ', '-'))
        if pk:
            propietario = str(pk).split('::', 1)[0]
        ids = [int(x.strip()) for x in str(datos.get('productos_ids', '')).split(',') if x.strip()]
        cuerpo = {'nombre': datos['nombre'], 'slug': datos.get('slug') or clave,
                  'descripcion': datos.get('descripcion', ''), 'imagen': imagen,
                  'productos_ids': ids, 'es_recomendada': datos.get('es_recomendada', False),
                  'creada': datos.get('creada')}
        return api_cliente.guardar_dato_web('coleccion', propietario, clave,
                                            {k: v for k, v in cuerpo.items() if v is not None})
    raise ValueError('La sección no se puede guardar por esta API.')


def eliminar(recurso, pk):
    if recurso == 'productos':
        return api_cliente.eliminar_producto_catalogo(int(pk))
    if recurso == 'categorias':
        return api_cliente.eliminar_categoria_catalogo(int(pk))
    if recurso == 'materiales':
        return api_cliente.eliminar_material(int(pk))
    if recurso == 'tendencias':
        return api_cliente.eliminar_tendencia(int(pk))
    if recurso == 'colecciones':
        propietario, clave = str(pk).split('::', 1)
        return api_cliente.eliminar_dato_web('coleccion', propietario, clave)
    raise ValueError('La sección no se puede eliminar por esta API.')
