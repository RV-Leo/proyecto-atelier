"""Formularios de administración: cuentas en Django, negocio en Spring/Supabase."""

from django import forms
from django.contrib.auth import get_user_model
from django.contrib.auth.forms import UserCreationForm

from catalogo import api_cliente


class UsuarioAdminForm(forms.ModelForm):
    """Edición de datos de cuenta sin exponer contraseñas ni permisos de staff."""

    class Meta:
        model = get_user_model()
        fields = ('username', 'first_name', 'last_name', 'email', 'is_active')
        labels = {
            'username': 'Nombre de usuario', 'first_name': 'Nombre',
            'last_name': 'Apellido', 'email': 'Correo electrónico',
            'is_active': 'Cuenta activa',
        }


class UsuarioNuevoAdminForm(UserCreationForm):
    """Crea una cuenta cliente con contraseña cifrada por Django."""

    class Meta:
        model = get_user_model()
        fields = ('username', 'first_name', 'last_name', 'email')
        labels = {
            'username': 'Nombre de usuario', 'first_name': 'Nombre',
            'last_name': 'Apellido', 'email': 'Correo electrónico',
        }


class BaseApiForm(forms.Form):
    imagen = forms.URLField(
        required=False, label='URL de imagen',
        help_text='Usa una URL pública. La subida a Supabase Storage se configura por separado.',
        widget=forms.URLInput(attrs={'placeholder': 'https://…'}),
    )
    archivo_imagen = forms.ImageField(
        required=False, label='O subir una imagen',
        help_text='Se guardará en Supabase Storage y estará disponible para todo el equipo.',
    )


class ProductoAdminForm(BaseApiForm):
    nombre = forms.CharField(max_length=120, label='Nombre')
    slug = forms.SlugField(max_length=140, required=False, label='Slug',
                           help_text='Opcional. Se genera desde el nombre si se deja vacío.')
    descripcion = forms.CharField(label='Descripción', widget=forms.Textarea(attrs={'rows': 4}))
    tipo = forms.ChoiceField(label='Tipo', choices=(('PRENDA', 'Prenda'), ('TELA', 'Tela'), ('ACCESORIO', 'Accesorio')))
    categoria_id = forms.ChoiceField(label='Categoría')
    estilo = forms.CharField(max_length=80, required=False, label='Estilo')
    temporada = forms.ChoiceField(label='Temporada', choices=(('PV', 'Primavera-Verano'), ('OI', 'Otoño-Invierno'), ('AT', 'Atemporal')))
    color = forms.CharField(max_length=60, required=False, label='Color')
    composicion = forms.CharField(max_length=120, required=False, label='Composición')
    precio = forms.DecimalField(min_value=0, max_digits=10, decimal_places=2, label='Precio')
    unidades = forms.IntegerField(min_value=0, label='Unidades disponibles')
    es_destacado = forms.BooleanField(required=False, label='Mostrar como destacado')
    es_tendencia = forms.BooleanField(required=False, label='Marcar como tendencia')
    es_nuevo = forms.BooleanField(required=False, label='Marcar como novedad')

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        try:
            categorias = api_cliente.listar_categorias_catalogo()
            self.fields['categoria_id'].choices = [('', 'Selecciona una categoría')] + [
                (str(c.id), c.nombre) for c in categorias
            ]
        except api_cliente.ApiNoDisponible:
            self.fields['categoria_id'].choices = [('', 'API no disponible')]


class CategoriaAdminForm(forms.Form):
    nombre = forms.CharField(max_length=80, label='Nombre')
    slug = forms.SlugField(max_length=90, required=False, label='Slug',
                           help_text='Opcional. Se genera desde el nombre si se deja vacío.')
    descripcion = forms.CharField(required=False, label='Descripción', widget=forms.Textarea(attrs={'rows': 4}))
    orden = forms.IntegerField(min_value=0, initial=0, label='Orden')


class MaterialAdminForm(forms.Form):
    nombre = forms.CharField(max_length=150, label='Nombre')
    slug = forms.SlugField(max_length=140, required=False, label='Slug',
                           help_text='Opcional. Se genera automáticamente desde el nombre.')
    tipo = forms.CharField(max_length=40, label='Categoría o tipo de material')
    color = forms.CharField(max_length=50, required=False, label='Color')
    composicion = forms.CharField(max_length=120, required=False, label='Composición')
    tipo_tela = forms.CharField(max_length=80, required=False, label='Tipo o acabado')
    ubicacion = forms.CharField(max_length=80, required=False, label='Ubicación')
    unidad = forms.ChoiceField(label='Unidad de medida', choices=(
        ('METRO', 'Metro'), ('ROLLO', 'Rollo'), ('KILOGRAMO', 'Kilogramo'), ('UNIDAD', 'Unidad'),
    ))
    stock = forms.DecimalField(min_value=0, max_digits=12, decimal_places=3, label='Cantidad disponible')
    stock_minimo = forms.DecimalField(min_value=0, max_digits=12, decimal_places=3, initial=0, label='Stock mínimo')
    proveedor = forms.CharField(max_length=120, required=False, label='Proveedor')
    precio_unitario = forms.DecimalField(min_value=0, max_digits=12, decimal_places=2, required=False, label='Precio unitario')
    activo = forms.BooleanField(required=False, initial=True, label='Activo')


class TendenciaAdminForm(BaseApiForm):
    titulo = forms.CharField(max_length=200, label='Nombre')
    slug = forms.SlugField(max_length=120, required=False, label='Slug')
    tipo = forms.ChoiceField(label='Tipo', choices=(('COLOR', 'Color'), ('TELA', 'Tela'), ('ESTILO', 'Estilo'), ('PRENDA', 'Prenda'), ('TEMPORADA', 'Temporada')))
    temporada = forms.CharField(max_length=60, required=False, label='Temporada')
    color = forms.CharField(max_length=20, required=False, label='Color (hexadecimal)')
    popularidad = forms.IntegerField(min_value=0, max_value=100, initial=0, label='Popularidad (%)')
    activa = forms.BooleanField(required=False, initial=True, label='Activa')
    orden = forms.IntegerField(min_value=0, initial=0, label='Orden')
    region = forms.ChoiceField(label='Región', choices=(('EUROPA', 'Europa'), ('AMERICA', 'América'), ('GLOBAL', 'Global')))
    fuente = forms.ChoiceField(label='Fuente', choices=(('PINTEREST', 'Pinterest'), ('TIENDA_MARCA', 'Tienda de marca'), ('OTRO', 'Otra')))
    url_origen = forms.URLField(max_length=500, label='URL de origen')
    colores = forms.CharField(max_length=200, required=False, label='Colores')
    estilo = forms.CharField(max_length=40, required=False, label='Estilo')
    tela = forms.CharField(max_length=80, required=False, label='Tela')


class ColeccionAdminForm(BaseApiForm):
    nombre = forms.CharField(max_length=100, label='Nombre')
    slug = forms.SlugField(max_length=120, required=False, label='Slug')
    descripcion = forms.CharField(required=False, label='Descripción', widget=forms.Textarea(attrs={'rows': 4}))
    propietario = forms.CharField(max_length=150, required=False, label='Usuario propietario',
                                  help_text='Déjalo vacío para una colección curada por ATELIER.')
    productos_ids = forms.CharField(required=False, label='IDs de productos',
                                    help_text='IDs separados por comas.')
    es_recomendada = forms.BooleanField(required=False, label='Mostrar como recomendada')


FORMULARIOS_GESTION = {
    'productos': ProductoAdminForm,
    'categorias': CategoriaAdminForm,
    'materiales': MaterialAdminForm,
    'tendencias': TendenciaAdminForm,
    'colecciones': ColeccionAdminForm,
    'usuarios': UsuarioAdminForm,
}
