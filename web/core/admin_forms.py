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


def _formulario(modelo, campos, etiquetas=None):
    ayudas = {}
    if 'slug' in campos:
        ayudas['slug'] = 'Opcional. Déjalo vacío para generarlo automáticamente desde el nombre.'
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
    )),
    'tendencias': _formulario(Tendencia, (
        'nombre', 'slug', 'descripcion', 'tipo', 'temporada', 'color', 'popularidad',
        'imagen', 'activa', 'orden',
    )),
    'colecciones': _formulario(Coleccion, (
        'usuario', 'nombre', 'descripcion', 'imagen', 'productos', 'es_recomendada',
    )),
    'usuarios': UsuarioAdminForm,
}
