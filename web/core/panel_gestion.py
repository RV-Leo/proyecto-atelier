"""Vistas CRUD para las pantallas administrativas propias de ATELIER."""

from dataclasses import dataclass

from django.contrib import messages
from django.contrib.auth import get_user_model
from django.db import transaction
from django.db.models import Q
from django.db.models.deletion import ProtectedError
from django.http import Http404, HttpResponseNotAllowed
from django.shortcuts import get_object_or_404, redirect, render
from django.urls import reverse

from catalogo.models import Categoria, Material, Producto
from cuentas.models import Coleccion
from disenador.models import PropuestaDiseno
from tendencias.models import Tendencia

from .admin_forms import FORMULARIOS_GESTION, UsuarioNuevoAdminForm
from .auditoria import registrar_cambio
from .models import EventoAuditoria
from .permisos import administrador_requerido
from disenador.repositories import DisenadorRepository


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
    'productos': RecursoAdmin(
        'Productos', 'producto', 'Prendas, telas y accesorios del catálogo.', Producto,
        (('nombre', 'Producto'), ('tipo', 'Tipo'), ('categoria', 'Categoría'),
         ('precio', 'Precio'), ('unidades', 'Unidades'), ('estado', 'Estado')),
        ('nombre', 'descripcion', 'color', 'composicion', 'estilo'),
    ),
    'categorias': RecursoAdmin(
        'Categorías', 'categoría', 'Organiza los productos y materiales del catálogo.', Categoria,
        (('nombre', 'Categoría'), ('descripcion', 'Descripción'), ('orden', 'Orden')),
        ('nombre', 'descripcion'),
    ),
    'materiales': RecursoAdmin(
        'Inventario', 'material', 'Telas, avíos y existencias disponibles para producción.', Material,
        (('nombre', 'Material'), ('categoria', 'Categoría'), ('color', 'Color'),
         ('cantidad', 'Cantidad'), ('unidad_medida', 'Unidad'), ('estado', 'Estado')),
        ('nombre', 'categoria', 'color', 'composicion', 'ubicacion'),
    ),
    'tendencias': RecursoAdmin(
        'Tendencias', 'tendencia', 'Colores, materiales y estilos destacados.', Tendencia,
        (('nombre', 'Tendencia'), ('tipo', 'Tipo'), ('temporada', 'Temporada'),
         ('popularidad', 'Popularidad'), ('activa', 'Activa')),
        ('nombre', 'descripcion', 'temporada'),
    ),
    'propuestas': RecursoAdmin(
        'Diseños y propuestas', 'propuesta', 'Propuestas generadas por el diseñador de ATELIER.',
        PropuestaDiseno,
        (('usuario', 'Usuario'), ('tipo_prenda', 'Prenda'), ('estilo', 'Estilo'),
         ('es_favorita', 'Favorita'), ('creada', 'Creada')),
        ('prompt', 'resultado_resumen', 'usuario__username', 'tipo_prenda', 'estilo'),
        editable=False, eliminable=False,
    ),
    'colecciones': RecursoAdmin(
        'Colecciones', 'colección', 'Colecciones curadas de ATELIER y de clientes.', Coleccion,
        (('nombre', 'Colección'), ('usuario', 'Propietario'),
         ('productos_count', 'Productos'), ('es_recomendada', 'Recomendada'), ('creada', 'Creada')),
        ('nombre', 'descripcion', 'usuario__username'),
    ),
    'usuarios': RecursoAdmin(
        'Usuarios', 'usuario', 'Cuentas registradas y estado de acceso.', get_user_model(),
        (('username', 'Usuario'), ('email', 'Correo'), ('first_name', 'Nombre'),
         ('rol', 'Rol'), ('groups', 'Grupos'), ('is_active', 'Activo'), ('date_joined', 'Registro')),
        ('username', 'email', 'first_name', 'last_name'),
        eliminable=False,
    ),
}


def _recurso_o_404(slug):
    try:
        return RECURSOS[slug]
    except KeyError as exc:
        raise Http404('Sección administrativa no encontrada.') from exc


def _filas(recurso, consulta=''):
    if recurso.modelo is PropuestaDiseno:
        objetos = DisenadorRepository().propuestas_todas()
        if consulta:
            terminos = (consulta.lower(),)
            objetos = [o for o in objetos if any(t in str(valor).lower() for t in terminos
                for valor in (o.prompt, o.resultado_resumen, o.usuario.get_username(), o.tipo_prenda, o.estilo))]
        filas = []
        for objeto in objetos[:300]:
            filas.append({'objeto': objeto, 'celdas': [
                {'etiqueta': etiqueta, 'valor': str(getattr(objeto, campo, '—') or '—')}
                for campo, etiqueta in recurso.columnas
            ]})
        return filas, len(objetos)
    queryset = recurso.modelo.objects.all()
    if recurso.modelo is Producto:
        queryset = queryset.select_related('categoria')
    elif recurso.modelo is PropuestaDiseno:
        queryset = queryset.select_related('usuario')
    elif recurso.modelo is Coleccion:
        queryset = queryset.select_related('usuario')
    elif recurso.modelo is get_user_model():
        queryset = queryset.order_by('-date_joined')

    if consulta:
        filtro = Q()
        for campo in recurso.busqueda:
            filtro |= Q(**{f'{campo}__icontains': consulta})
        queryset = queryset.filter(filtro)

    filas = []
    for objeto in queryset[:300]:
        celdas = []
        for campo, etiqueta in recurso.columnas:
            mostrar = getattr(objeto, f'get_{campo}_display', None)
            valor = mostrar() if callable(mostrar) else getattr(objeto, campo, '—')
            if campo == 'rol' and recurso.modelo is get_user_model():
                if objeto.is_superuser:
                    valor = 'Superusuario'
                elif objeto.is_staff or objeto.groups.filter(name='Administradores').exists():
                    valor = 'Administrador'
                else:
                    valor = 'Cliente'
            if campo == 'groups' and recurso.modelo is get_user_model():
                valor = ', '.join(objeto.groups.values_list('name', flat=True)) or '—'
            if campo == 'productos_count' and isinstance(objeto, Coleccion):
                valor = objeto.productos.count()
            if campo == 'estado' and isinstance(objeto, Producto):
                valor = objeto.estado or 'Regular'
            if campo == 'estado' and isinstance(objeto, Material):
                valor = objeto.estado.capitalize()
            if campo == 'usuario' and isinstance(objeto, Coleccion) and valor is None:
                valor = 'ATELIER'
            if campo == 'precio' or campo == 'precio_unitario':
                valor = f'$ {valor}'
            if campo == 'popularidad':
                valor = f'{valor}%'
            if campo == 'creada' or campo == 'date_joined':
                valor = valor.strftime('%d/%m/%Y') if valor else '—'
            if isinstance(valor, bool):
                valor = 'Sí' if valor else 'No'
            celdas.append({'etiqueta': etiqueta, 'valor': str(valor) if valor is not None else '—'})
        filas.append({'objeto': objeto, 'celdas': celdas})
    return filas, queryset.count()


@administrador_requerido
def lista(request, recurso):
    config = _recurso_o_404(recurso)
    consulta = request.GET.get('q', '').strip()[:100]
    filas, total = _filas(config, consulta)
    return render(request, 'panel/gestion_lista.html', {
        'recurso': recurso,
        'config': config,
        'filas': filas,
        'total': total,
        'consulta': consulta,
        'formulario_disponible': recurso in FORMULARIOS_GESTION,
    })


@administrador_requerido
def formulario(request, recurso, pk=None):
    config = _recurso_o_404(recurso)
    if not config.editable or recurso not in FORMULARIOS_GESTION:
        raise Http404('Esta sección es de consulta.')

    objeto = get_object_or_404(config.modelo, pk=pk) if pk is not None else None
    clase_formulario = (
        UsuarioNuevoAdminForm if recurso == 'usuarios' and objeto is None
        else FORMULARIOS_GESTION[recurso]
    )
    if request.method == 'POST':
        form = clase_formulario(request.POST, request.FILES, instance=objeto)
        if form.is_valid():
            with transaction.atomic():
                objeto_guardado = form.save()
                accion = (
                    EventoAuditoria.Accion.ACTUALIZAR if objeto is not None
                    else EventoAuditoria.Accion.CREAR
                )
                registrar_cambio(request, objeto_guardado, accion, formulario=form)
            messages.success(request, f'El {config.singular} se guardó correctamente.')
            return redirect('panel:gestion', recurso=recurso)
    else:
        form = clase_formulario(instance=objeto)

    return render(request, 'panel/gestion_formulario.html', {
        'recurso': recurso,
        'config': config,
        'form': form,
        'objeto': objeto,
    })


@administrador_requerido
def eliminar(request, recurso, pk):
    config = _recurso_o_404(recurso)
    if request.method != 'POST':
        return HttpResponseNotAllowed(['POST'])
    if not config.eliminable:
        raise Http404('No se permite eliminar registros de esta sección.')

    objeto = get_object_or_404(config.modelo, pk=pk)
    try:
        with transaction.atomic():
            registrar_cambio(request, objeto, EventoAuditoria.Accion.ELIMINAR)
            objeto.delete()
    except ProtectedError:
        messages.error(request, f'No se puede eliminar el {config.singular} porque otros registros lo utilizan.')
        return redirect('panel:gestion', recurso=recurso)
    messages.success(request, f'El {config.singular} se eliminó correctamente.')
    return redirect('panel:gestion', recurso=recurso)
