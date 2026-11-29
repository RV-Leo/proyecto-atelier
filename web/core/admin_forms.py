"""Formularios de las pantallas administrativas propias de ATELIER."""

from django import forms
from django.contrib.auth import get_user_model
from django.contrib.auth.forms import UserCreationForm
from django.forms import modelform_factory

from catalogo.models import Categoria, Material, Producto
from cuentas.models import Coleccion
from tendencias.models import Tendencia


class UsuarioAdminForm(forms.ModelForm):
    """Edición de datos de cuenta sin exponer contraseñas ni permisos de staff."""

    class Meta:
        model = get_user_model()
        fields = ('username', 'first_name', 'last_name', 'email', 'is_active')
        labels = {
            'username': 'Nombre de usuario',
            'first_name': 'Nombre',
            'last_name': 'Apellido',
            'email': 'Correo electrónico',
            'is_active': 'Cuenta activa',
        }


class UsuarioNuevoAdminForm(UserCreationForm):
    """Crea una cuenta cliente con contraseña cifrada por Django."""

    class Meta:
        model = get_user_model()
        fields = ('username', 'first_name', 'last_name', 'email')
        labels = {
            'username': 'Nombre de usuario',
            'first_name': 'Nombre',
            'last_name': 'Apellido',
            'email': 'Correo electrónico',
        }


def _formulario(modelo, campos, etiquetas=None, ayudas_extra=None):
    ayudas = {}
    if 'slug' in campos:
        ayudas['slug'] = 'Opcional. Déjalo vacío para generarlo automáticamente desde el nombre.'
    ayudas.update(ayudas_extra or {})
    return modelform_factory(
        modelo,
        fields=campos,
        labels=etiquetas or {},
        help_texts=ayudas,
        widgets={
            'descripcion': forms.Textarea(attrs={'rows': 4}),
            'bio': forms.Textarea(attrs={'rows': 4}),
            'prompt': forms.Textarea(attrs={'rows': 4}),
        },
    )


FORMULARIOS_GESTION = {
    'productos': _formulario(Producto, (
        'nombre', 'slug', 'descripcion', 'tipo', 'categoria', 'estilo', 'temporada',
        'color', 'composicion', 'precio', 'unidades', 'imagen', 'es_destacado',
        'es_tendencia', 'es_nuevo',
    )),
    'categorias': _formulario(Categoria, ('nombre', 'descripcion', 'orden')),
    'materiales': _formulario(Material, (
        'nombre', 'slug', 'categoria', 'color', 'composicion', 'tipo_tela', 'cantidad',
        'unidad_medida', 'stock_minimo', 'precio_unitario', 'ubicacion',
    ), ayudas_extra={
        'nombre': 'Nombre con el que identificarás el material en el inventario.',
        'categoria': 'Grupo al que pertenece, por ejemplo: telas, hilos o avíos.',
        'color': 'Color o estampado. Es opcional si el material no tiene uno específico.',
        'composicion': 'Fibras o componentes, por ejemplo: 100 % algodón o algodón y lino.',
        'tipo_tela': 'Tipo o acabado de la tela, por ejemplo: popelina, denim o satén.',
        'cantidad': 'Existencia actual disponible. Usa la unidad seleccionada a la derecha.',
        'unidad_medida': 'Elige cómo se controla el material: metro para tela por longitud, rollo para rollos completos, kilogramo para materiales por peso o unidad para piezas y avíos.',
        'stock_minimo': 'Nivel de alerta: el inventario se considera bajo cuando llega a esta cantidad o menos.',
        'precio_unitario': 'Costo de una unidad de medida seleccionada; usa la misma unidad del inventario.',
        'ubicacion': 'Lugar donde se guarda, por ejemplo: almacén, estante o sección.',
    }),
    'tendencias': _formulario(Tendencia, (
        'nombre', 'slug', 'descripcion', 'tipo', 'temporada', 'color', 'popularidad',
        'imagen', 'activa', 'orden',
    )),
    'colecciones': _formulario(Coleccion, (
        'usuario', 'nombre', 'descripcion', 'imagen', 'productos', 'es_recomendada',
    )),
    'usuarios': UsuarioAdminForm,
}
