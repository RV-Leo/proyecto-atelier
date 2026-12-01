"""Servicio de generación de propuestas de diseño.

Arquitectura preparada para conectar un modelo real (familia Qwen, p. ej.
Qwen-Image) en el futuro. Por defecto se usa el proveedor de demostración,
que genera propuestas simuladas usando el inventario real del proyecto.
Las propuestas de demostración se identifican claramente en la interfaz.
"""

import random
import re
import base64
import unicodedata
from urllib.parse import urlparse
from catalogo import api_cliente

from django.conf import settings

from core.placeholder import generar_textura_tela
from .ia_gateway import ClientePuenteIA, PuenteIAError, descargar_imagen_backend, solicitar_backend

SUFIJOS_DESCRIPCION = [
    'con acabados limpios y silueta relajada',
    'con caída fluida y líneas depuradas',
    'de corte contemporáneo con detalles sutiles',
    'con acentos oversize y lenguaje editorial',
]


class ProveedorDiseno:
    """Interfaz común para los proveedores de propuestas."""

    nombre = 'base'

    def generar(self, resumen, opciones):
        raise NotImplementedError


class ProveedorDemo(ProveedorDiseno):
    """Proveedor de demostración: combina la descripción con el inventario real.

    No genera imágenes reales: se trata de una simulación funcional, marcada
    como tal, que prepara el camino para el modelo de IA definitivo.
    """

    nombre = 'demo'

    def __init__(self, esfuerzo=3):
        self.esfuerzo = int(esfuerzo)

    def _materiales_disponibles(self, paleta):
        inventario = api_cliente.listar_materiales()
        materiales = [m for m in inventario if m.disponible]
        if not materiales:
            return [], False, False
        relacionados = []
        for m in materiales:
            if any(p in m.nombre.lower() or p in m.color.lower() for p in paleta.split(',')):
                relacionados.append(m)
        stock = len(materiales)
        hay_stock_bajo = any(m.stock_bajo for m in materiales)
        hay_agotados = any(m.agotado for m in inventario)
        return (relacionados or materiales[:3]), hay_stock_bajo, hay_agotados

    def generar(self, resumen, opciones):
        rng = random.Random(repr({**opciones, 'texto': resumen}))
        paleta = opciones.get('paleta', 'neutros')
        tipo = opciones.get('tipo_prenda', 'prenda')
        estilo = opciones.get('estilo', 'minimalista')

        materiales, hay_stock_bajo, hay_agotados = self._materiales_disponibles(paleta)

        lista_materiales = ', '.join(m.nombre for m in materiales) or 'sin materiales registrados'
        viabilidad = 'OK'
        nota = ''
        if hay_agotados:
            viabilidad = 'con ajustes'
            nota = ' Algunos materiales están agotados; se revisó la disponibilidad real.'
        elif hay_stock_bajo:
            viabilidad = 'con ajustes'
            nota = ' Varios materiales tienen stock bajo; se recomienda reponer antes de producir.'
        elif not materiales:
            viabilidad = 'sin inventario'

        propuestas = []
        for i in range(self.esfuerzo):
            sufijo = rng.choice(SUFIJOS_DESCRIPCION)
            nombre = f'propuesta_{tipo}_{estilo}_{i + 1}'
            imagen = generar_textura_tela(
                f'disenador/{nombre}',
                color_inicio=rng.choice(['#2E4A66', '#8AA1B4', '#5D4037', '#37474F']),
                color_fin=rng.choice(['#102238', '#B8CBD5', '#8D6E63', '#607D8B']),
                semilla=rng.randint(1, 9999),
            )
            propuestas.append({
                'titulo': f'Propuesta {i + 1} · {tipo.title()} {estilo.title()}',
                'resumen': f'{resumen.capitalize().rstrip(".")}. {sufijo.capitalize()}.',
                'paleta': paleta,
                'materiales': lista_materiales,
                'viabilidad': viabilidad,
                'nota': nota,
                'imagen': imagen,
            })
        return {
            'propuestas': propuestas,
            'intro': 'Estas propuestas son simuladas. '
                     'Reflejan tu descripción y el inventario real de ATELIER.',
            'demostracion': True,
        }


class ProveedorQwen(ProveedorDiseno):
    """Integración futura con modelos Qwen (Qwen-Image / Qwen-Image-Edit).

    Aún no está conectada: al seleccionarla devuelve un error claro para no
    presentar resultados simulados como si fueran reales.
    """

    nombre = 'qwen'

    def __init__(self, url_base):
        self.url_base = url_base

    def generar(self, resumen, opciones):
        raise NotImplementedError(
            'El proveedor Qwen-Image aún no está conectado. '
            'Usa el proveedor "demo" mientras se implementa la integración.'
        )


class ProveedorBackend(ProveedorDiseno):
    """Genera imágenes y guarda el resultado del backend de Atelier."""

    nombre = 'backend'

    def generar(self, resumen, opciones):
        tipo = opciones.get('tipo_prenda', 'prenda')
        estilo = opciones.get('estilo', 'minimalista')
        solicitud = {
            'nombre': resumen[:120] or f'{tipo} {estilo}',
            'tipoPrenda': tipo,
            'estilo': estilo,
            'colores': opciones.get('paleta', ''),
            'tela': opciones.get('tela', ''),
            'descripcion': resumen,
        }
        prenda = solicitar_backend('/api/v1/prendas', cuerpo=solicitud)
        prenda_id = prenda.get('id') if isinstance(prenda, dict) else None
        if not prenda_id:
            raise PuenteIAError('El backend no devolvió la prenda solicitada.')

        imagenes = solicitar_backend(
            f'/api/v1/prendas/{prenda_id}/diseno/propuestas',
            cuerpo={'cantidad': 1},
            timeout=getattr(settings, 'AI_BACKEND_IMAGE_TIMEOUT', 240),
        )
        if not isinstance(imagenes, list) or not imagenes:
            raise PuenteIAError('El proveedor de IA no generó imágenes para esta idea.')

        propuestas = []
        for indice, imagen in enumerate(imagenes, start=1):
            url = imagen.get('imagenUrl') if isinstance(imagen, dict) else None
            if not url:
                continue
            contenido = descargar_imagen_backend(url)
            sufijo = re.sub(r'[^a-zA-Z0-9]+', '-', f'{tipo}-{estilo}').strip('-').lower()
            extension = urlparse(url).path.rsplit('.', 1)[-1].lower()
            if extension not in {'png', 'jpg', 'jpeg', 'webp'}:
                extension = 'png'
            propuestas.append({
                'titulo': f'Propuesta {indice} · {tipo.title()} {estilo.title()}',
                'resumen': imagen.get('promptUsado') or resumen,
                'imagen_bytes': contenido,
                'imagen_nombre': f'propuesta-{prenda_id}-{indice}-{sufijo}.{extension}',
                'materiales': 'Por verificar en el inventario',
                'viabilidad': 'Pendiente de consulta al inventario',
            })
        if not propuestas:
            raise PuenteIAError('El backend respondió, pero no devolvió imágenes utilizables.')
        return {
            'propuestas': propuestas,
            'intro': 'Imágenes generadas por IA y guardadas en ATELIER.',
            'demostracion': False,
        }

    def editar(self, propuesta, instruccion):
        if not propuesta.imagen:
            raise PuenteIAError('No se encontró una imagen anterior para editar.')
        propuesta.imagen.open('rb')
        try:
            contenido = propuesta.imagen.read()
        finally:
            propuesta.imagen.close()
        encoded = base64.b64encode(contenido).decode('ascii')
        nombre = propuesta.imagen.name.lower()
        tipo = ('image/jpeg' if nombre.endswith(('.jpg', '.jpeg')) else
                'image/webp' if nombre.endswith('.webp') else 'image/png')
        bytes_imagen, ruta = ClientePuenteIA().editar_imagen(instruccion, encoded, tipo)
        extension = ruta.rsplit('.', 1)[-1].split('?', 1)[0]
        if extension not in {'png', 'jpg', 'jpeg', 'webp'}:
            extension = 'png'
        return bytes_imagen, f'edicion-{propuesta.pk}.{extension}'


def obtener_proveedor():
    """Devuelve el proveedor configurado en settings.AI_PROVEEDOR."""
    nombre = getattr(settings, 'AI_PROVEEDOR', 'backend')
    if nombre in {'backend', 'qwen'}:
        return ProveedorBackend()
    return ProveedorDemo()


def contexto_catalogo(texto, request=None):
    """Prepara datos reales de productos e inventario para el agente de chat."""
    ignorar = {
        'que', 'como', 'hay', 'tienen', 'tiene', 'quiero', 'ver', 'para', 'con', 'por',
        'una', 'uno', 'los', 'las', 'del', 'de', 'un', 'en', 'me', 'puedes', 'puedo',
        'recomiendas', 'recomendar', 'dime', 'hola', 'favor', 'consulta', 'consultar',
        'consulta', 'revisa', 'revisar', 'actual', 'actuales', 'actualmente', 'atelier',
        'catalogo', 'productos', 'producto', 'materiales', 'material', 'inventario',
        'telas', 'tela', 'disponibles', 'disponible', 'precios', 'precio', 'existencias',
        'existencia', 'resumen', 'resume', 'indica', 'indicar', 'destaca', 'destacar',
        'dime', 'estado', 'unidad', 'unitario', 'cantidades', 'cantidad', 'stock',
        'bajo', 'baja', 'agotado', 'agotados', 'agotada', 'agotadas', 'minimo',
        'minima', 'cual', 'cuales', 'si', 'sin', 'datos', 'reales', 'producir',
        'produccion', 'fabricar', 'fabricacion', 'prenda', 'prendas', 'confeccionar',
        'confeccion', 'ayudame', 'evaluar', 'viabilidad', 'alcanza', 'material',
        'antes', 'concluir', 'producir', 'quiero', 'saber', 'actuales', 'existencia',
        'coincidencias', 'coincidencia', 'indicalo', 'indicala', 'claramente', 'inventar',
        'inventes', 'otro', 'otra', 'nombre', 'tipo', 'proyecto', 'sus', 'preguntame',
        'pregunta', 'preguntar', 'preguntarle', 'su', 'las', 'ellos', 'ellas', 'quiere',
    }

    def normalizar(valor):
        return ''.join(
            letra for letra in unicodedata.normalize('NFD', str(valor or '').casefold())
            if unicodedata.category(letra) != 'Mn'
        )

    texto_normalizado = normalizar(texto)
    palabras = [palabra for palabra in re.findall(r'[a-z0-9]+', texto_normalizado)
                if len(palabra) > 2 and palabra not in ignorar]
    pagina = api_cliente.listar_productos_catalogo(pagina=1, tamano=100)
    productos = pagina.object_list
    materiales = api_cliente.listar_materiales()

    def coincide(registro, campos):
        contenido = normalizar(' '.join(str(campo or '') for campo in campos))
        return any(palabra in contenido for palabra in palabras)

    productos_filtrados = [p for p in productos if coincide(p, (
        p.nombre, p.descripcion, p.composicion, p.color, p.tipo,
    ))] if palabras else productos
    materiales_filtrados = [m for m in materiales if coincide(m, (
        m.nombre, m.tipo, m.color, m.composicion, m.acabado,
    ))] if palabras else materiales

    consulta_inventario = any(termino in texto_normalizado for termino in (
        'inventario', 'stock', 'material', 'tela', 'existencia', 'produccion', 'fabricar',
    ))
    consulta_alertas = any(termino in texto_normalizado for termino in (
        'bajo', 'agotado', 'minimo', 'alerta',
    ))
    if consulta_inventario and consulta_alertas:
        materiales_filtrados = [m for m in materiales if m.stock_bajo or m.agotado]
    elif consulta_inventario and not palabras:
        materiales_filtrados = materiales

    productos_filtrados = productos_filtrados[:8]
    materiales_filtrados = materiales_filtrados[:20]
    if palabras and not productos_filtrados and not materiales_filtrados:
        return (
            'No se encontraron coincidencias en el catálogo ni en el inventario actual de ATELIER. '
            'Indícalo claramente y pide otro nombre, tipo o material. No inventes productos, precios ni existencias.'
        )

    lineas_productos = []
    for producto in productos_filtrados:
        disponibilidad = 'disponible' if producto.disponible else 'agotado'
        enlace = request.build_absolute_uri(producto.get_absolute_url()) if request else producto.get_absolute_url()
        lineas_productos.append(
            f'- {producto.nombre} ({producto.get_tipo_display()}): S/ {producto.precio}; {disponibilidad}; '
            f'existencias {producto.unidades}; color {producto.color or "no indicado"}; '
            f'composición {producto.composicion or "no indicada"}; '
            f'{producto.descripcion[:220]}; enlace {enlace}'
        )

    lineas_materiales = []
    for material in materiales_filtrados:
        lineas_materiales.append(
            f'- {material.nombre} ({material.tipo or "material"}): stock {material.stock:g} '
            f'{material.get_unidad_medida_display() or "unidades"}; mínimo {material.stock_minimo:g}; '
            f'estado {material.get_estado_display()}; precio unitario S/ {material.precio_unitario:g}; '
            f'color {material.color or "no indicado"}; composición {material.composicion or "no indicada"}'
        )

    secciones = [
        'Datos actuales de ATELIER consultados en la API de negocio conectada a Supabase. '
        'Responde solo con estos registros; si falta un dato, dilo y no lo inventes.'
    ]
    if lineas_productos:
        secciones.append('CATÁLOGO DE PRODUCTOS:\n' + '\n'.join(lineas_productos))
    if lineas_materiales:
        secciones.append('INVENTARIO DE MATERIALES:\n' + '\n'.join(lineas_materiales))
    elif consulta_inventario:
        secciones.append('No hay materiales registrados que coincidan con esta consulta.')
    return '\n\n'.join(secciones)
