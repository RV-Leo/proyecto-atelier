"""Formularios de cuentas: registro, perfil y colecciones."""

from django import forms
from django.contrib.auth.forms import UserCreationForm
from django.contrib.auth.models import User

class RegistroForm(UserCreationForm):
    """Registro de nuevos usuarios de la plataforma web."""

    email = forms.EmailField(label='Correo electrónico', required=True)

    class Meta:
        model = User
        fields = ['username', 'email', 'password1', 'password2']

    def clean_email(self):
        email = self.cleaned_data['email'].lower()
        if User.objects.filter(email__iexact=email).exists():
            raise forms.ValidationError('Ya existe una cuenta con este correo electrónico.')
        return email

    def save(self, commit=True):
        usuario = super().save(commit=False)
        usuario.email = self.cleaned_data['email'].lower()
        if commit:
            usuario.save()
        return usuario


class PerfilForm(forms.Form):
    """Edición de la información del perfil desde la web."""

    nombre_artistico = forms.CharField(label='Nombre artístico', max_length=80, required=False)
    bio = forms.CharField(label='Bio', max_length=400, required=False,
                          widget=forms.Textarea(attrs={'rows': 3}))
    ciudad = forms.CharField(label='Ciudad', max_length=80, required=False)
    preferencias = forms.CharField(label='Preferencias de diseño', max_length=600, required=False,
        help_text='Estilos, colores y telas que prefieres en tus propuestas.',
        widget=forms.Textarea(attrs={'rows': 3, 'placeholder': 'Ej.: telas naturales, paletas sobrias, siluetas amplias…'}))
    avatar = forms.ImageField(label='Avatar', required=False)
    acepta_comunicaciones = forms.BooleanField(label='Quiero recibir novedades', required=False)


class ColeccionForm(forms.Form):
    """Creación de colecciones de productos del usuario."""

    nombre = forms.CharField(label='Nombre', max_length=100)
    descripcion = forms.CharField(label='Descripción', required=False,
        widget=forms.Textarea(attrs={'rows': 3}))
    imagen = forms.ImageField(label='Imagen', required=False)
