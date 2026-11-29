"""Elimina las tablas de catálogo locales: la fuente de verdad es la API."""

from django.db import migrations


class Migration(migrations.Migration):

    dependencies = [
        ('catalogo', '0001_initial'),
        ('cuentas', '0002_productos_slugs'),
    ]

    operations = [
        migrations.DeleteModel(name='Producto'),
        migrations.DeleteModel(name='Categoria'),
        migrations.DeleteModel(name='Material'),
    ]
