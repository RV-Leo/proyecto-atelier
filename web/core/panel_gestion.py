"""Pantallas de gestión. Django autentica y presenta; Spring persiste negocio."""

from dataclasses import dataclass
from datetime import datetime, timezone
from uuid import uuid4

from django.contrib import messages
from django.contrib.auth import get_user_model
from django.db.models import Q
from django.http import Http404, HttpResponseNotAllowed
from django.shortcuts import get_object_or_404, redirect, render

from catalogo import api_cliente
from catalogo.models import Categoria, Material, Producto
from cuentas.models import Coleccion
from disenador.models import PropuestaDiseno
from tendencias.models import Tendencia

from . import gestion_api
from .admin_forms import FORMULARIOS_GESTION, UsuarioNuevoAdminForm
from .auditoria import registrar_cambio
from .models import EventoAuditoria
from .permisos import administrador_requerido


@dataclass(frozen=True)
class RecursoAdmin:
    nombre: str
    singular: str
    descripcion: str
    modelo: type
    columnas: tuple
    busqueda: tuple
    editable: bool = True
    eliminable: bool = True


RECURSOS = {
    'productos': RecursoAdmin('Productos', 'producto', 'Prendas, telas y accesorios del catálogo.', Producto,
        (('nombre', 'Producto'), ('tipo', 'Tipo'), ('categoria', 'Categoría'), ('precio', 'Precio'),
         ('unidades', 'Unidades'), ('estado', 'Estado')),
        ('nombre', 'descripcion', 'color', 'composicion', 'estilo')),
    'categorias': RecursoAdmin('Categorías', 'categoría', 'Organiza los productos del catálogo.', Categoria,
        (('nombre', 'Categoría'), ('descripcion', 'Descripción'), ('orden', 'Orden')),
        ('nombre', 'descripcion')),
    'materiales': RecursoAdmin('Inventario', 'material', 'Telas, avíos y existencias disponibles.', Material,
        (('nombre', 'Material'), ('categoria', 'Categoría'), ('color', 'Color'), ('cantidad', 'Cantidad'),
         ('unidad', 'Unidad'), ('estado', 'Estado')),
        ('nombre', 'categoria', 'color', 'proveedor')),
    'tendencias': RecursoAdmin('Tendencias', 'tendencia', 'Tendencias textiles almacenadas en Supabase.', Tendencia,
        (('nombre', 'Tendencia'), ('tipo', 'Tipo'), ('region', 'Región'), ('estilo', 'Estilo'), ('tela', 'Tela')),
        ('nombre', 'descripcion', 'region', 'estilo', 'tela')),
    'propuestas': RecursoAdmin('Diseños y propuestas', 'propuesta', 'Diseños generados por el asistente.',
        PropuestaDiseno, (('usuario', 'Usuario'), ('tipo_prenda', 'Prenda'), ('estilo', 'Estilo'),
        ('es_favorita', 'Favorita'), ('creada', 'Creada')),
        ('prompt', 'resultado_resumen', 'tipo_prenda', 'estilo'), editable=False, eliminable=False),
    'colecciones': RecursoAdmin('Colecciones', 'colección', 'Colecciones curadas y de clientes.', Coleccion,
        (('nombre', 'Colección'), ('usuario', 'Propietario'), ('productos_count', 'Productos'),
         ('es_recomendada', 'Recomendada'), ('creada', 'Creada')),
        ('nombre', 'descripcion', 'propietario')),
    'usuarios': RecursoAdmin('Usuarios', 'usuario', 'Cuentas registradas y estado de acceso.', get_user_model(),
        (('username', 'Usuario'), ('email', 'Correo'), ('first_name', 'Nombre'), ('rol', 'Rol'),
         ('groups', 'Grupos'), ('is_active', 'Activo'), ('date_joined', 'Registro')),
        ('username', 'email', 'first_name', 'last_name'), eliminable=False),
}


def _recurso_o_404(slug):
    try:
        return RECURSOS[slug]
    except KeyError as exc:
        raise Http404('Sección administrativa no encontrada.') from exc


def _valor(objeto, campo):
    valor = getattr(objeto, campo, '—')
    if campo == 'categoria' and hasattr(valor, 'nombre'):
        return valor.nombre
    if campo == 'usuario' and hasattr(valor, 'get_username'):
        return valor.get_username()
    if campo == 'unidad':
        metodo_unidad = getattr(objeto, 'get_unidad_medida_display', None)
        if callable(metodo_unidad):
            valor = metodo_unidad()
    metodo = getattr(objeto, 'get_%s_display' % campo, None)
    if callable(metodo):
        valor = metodo()
    if campo == 'estado' and hasattr(objeto, 'get_estado_display'):
        valor = objeto.get_estado_display()
    if campo in ('precio', 'precio_unitario') and valor not in (None, '—'):
        valor = '$ %s' % valor
    if campo in ('creada', 'date_joined') and hasattr(valor, 'strftime'):
        valor = valor.strftime('%d/%m/%Y')
    if isinstance(valor, bool):
        valor = 'Sí' if valor else 'No'
    return str(valor) if valor not in (None, '') else '—'


def _filas(recurso_slug, recurso, consulta=''):
    if recurso_slug == 'usuarios':
        queryset = recurso.modelo.objects.all().order_by('-date_joined')
        if consulta:
            filtro = Q()
            for campo in recurso.busqueda:
                filtro |= Q(**{'%s__icontains' % campo: consulta})
            queryset = queryset.filter(filtro)
        objetos = list(queryset[:300])
        total = queryset.count()
    else:
        objetos = gestion_api.listar(recurso_slug)
        if consulta:
            q = consulta.casefold()
            objetos = [o for o in objetos if q in ' '.join(
                str(getattr(o, campo, '')) for campo in recurso.busqueda
            ).casefold()]
        total = len(objetos)

    filas = []
    for objeto in objetos[:300]:
        celdas = []
        for campo, etiqueta in recurso.columnas:
            valor = _valor(objeto, campo)
            if campo == 'rol' and recurso_slug == 'usuarios':
                valor = 'Superusuario' if objeto.is_superuser else (
                    'Administrador' if objeto.is_staff or objeto.groups.filter(name='Administradores').exists()
                    else 'Cliente'
                )
            if campo == 'groups' and recurso_slug == 'usuarios':
                valor = ', '.join(objeto.groups.values_list('name', flat=True)) or '—'
            celdas.append({'etiqueta': etiqueta, 'valor': valor})
        filas.append({'objeto': objeto, 'celdas': celdas})
    return filas, total


def _auditar_api(request, recurso, pk, nombre, accion, formulario=None):
    if formulario:
        nombres = formulario.changed_data if accion == 'actualizar' else list(formulario.cleaned_data)
        cambios = []
        for campo in nombres:
            anterior = formulario.initial.get(campo) if accion == 'actualizar' else None
            actual = formulario.cleaned_data.get(campo)
            cambios.append({
                'campo': campo.replace('_', ' '),
                'antes': str(anterior) if anterior not in (None, '') else None,
                'despues': str(actual) if actual not in (None, '') else None,
            })
    else:
        cambios = []
    datos = {
        'actor': request.user.get_username(), 'accion': accion,
        'aplicacion': recurso, 'modelo': recurso[:-1] if recurso.endswith('s') else recurso,
        'objeto_id': str(pk), 'objeto': str(nombre)[:240], 'cambios': cambios,
        'ip': request.META.get('REMOTE_ADDR'), 'creada': datetime.now(timezone.utc).isoformat(),
    }
    api_cliente.guardar_dato_web('auditoria', 'administracion', uuid4().hex, datos)


@administrador_requerido
def lista(request, recurso):
    config = _recurso_o_404(recurso)
    consulta = request.GET.get('q', '').strip()[:100]
    try:
        filas, total = _filas(recurso, config, consulta)
        error_api = ''
    except api_cliente.ApiNoDisponible as exc:
        filas, total, error_api = [], 0, str(exc)
    return render(request, 'panel/gestion_lista.html', {
        'recurso': recurso, 'config': config, 'filas': filas, 'total': total,
        'consulta': consulta, 'formulario_disponible': recurso in FORMULARIOS_GESTION,
        'error_api': error_api,
    })


@administrador_requerido
def formulario(request, recurso, pk=None):
    config = _recurso_o_404(recurso)
    if not config.editable or recurso not in FORMULARIOS_GESTION:
        raise Http404('Esta sección es de consulta.')
    es_usuario = recurso == 'usuarios'
    objeto = None
    if pk is not None:
        if es_usuario:
            objeto = get_object_or_404(config.modelo, pk=pk)
        else:
            try:
                objeto = gestion_api.buscar(recurso, pk)
            except (api_cliente.ApiNoDisponible, ValueError) as exc:
                if isinstance(exc, api_cliente.ApiNoDisponible):
                    messages.error(request, str(exc))
                    return redirect('panel:gestion', recurso=recurso)
                raise Http404('Registro no encontrado.') from exc
            if objeto is None:
                raise Http404('Registro no encontrado.')

    clase = UsuarioNuevoAdminForm if es_usuario and objeto is None else FORMULARIOS_GESTION[recurso]
    if request.method == 'POST':
        if es_usuario:
            form = clase(request.POST, instance=objeto)
        else:
            form = clase(request.POST, initial=gestion_api.inicial(recurso, objeto) if objeto else None)
        if form.is_valid():
            try:
                if es_usuario:
                    guardado = form.save()
                    registrar_cambio(request, guardado,
                        EventoAuditoria.Accion.ACTUALIZAR if objeto else EventoAuditoria.Accion.CREAR,
                        formulario=form)
                else:
                    datos = dict(form.cleaned_data)
                    archivo = datos.pop('archivo_imagen', None)
                    if archivo:
                        from catalogo.storage_supabase import subir_imagen
                        carpeta = {'productos': 'productos', 'colecciones': 'colecciones',
                                   'tendencias': 'tendencias', 'materiales': 'materiales'}[recurso]
                        datos['imagen'] = subir_imagen(archivo, carpeta)
                    guardado = gestion_api.guardar(recurso, datos, pk=pk)
                    guardado_pk = getattr(guardado, 'id', None) or pk or getattr(guardado, 'slug', None) or form.cleaned_data.get('slug') or form.cleaned_data.get('nombre')
                    _auditar_api(request, recurso, guardado_pk,
                        getattr(guardado, 'nombre', None) or form.cleaned_data.get('nombre') or form.cleaned_data.get('titulo'),
                        'actualizar' if objeto else 'crear', form)
            except api_cliente.ApiNoDisponible as exc:
                form.add_error(None, str(exc))
            else:
                messages.success(request, f'El {config.singular} se guardó en Supabase correctamente.')
                return redirect('panel:gestion', recurso=recurso)
    else:
        form = clase(instance=objeto) if es_usuario else clase(initial=gestion_api.inicial(recurso, objeto) if objeto else None)

    return render(request, 'panel/gestion_formulario.html', {
        'recurso': recurso, 'config': config, 'form': form, 'objeto': objeto,
    })


@administrador_requerido
def eliminar(request, recurso, pk):
    config = _recurso_o_404(recurso)
    if request.method != 'POST':
        return HttpResponseNotAllowed(['POST'])
    if not config.eliminable:
        raise Http404('No se permite eliminar registros de esta sección.')
    if recurso == 'usuarios':
        raise Http404('Las cuentas se desactivan desde el formulario.')
    try:
        objeto = gestion_api.buscar(recurso, pk)
        if objeto is None:
            raise Http404('Registro no encontrado.')
        nombre = getattr(objeto, 'nombre', None) or getattr(objeto, 'titulo', None) or str(pk)
        gestion_api.eliminar(recurso, pk)
        _auditar_api(request, recurso, pk, nombre, 'eliminar')
    except api_cliente.ApiNoDisponible as exc:
        messages.error(request, str(exc))
        return redirect('panel:gestion', recurso=recurso)
    messages.success(request, f'El {config.singular} se eliminó de Supabase correctamente.')
    return redirect('panel:gestion', recurso=recurso)
