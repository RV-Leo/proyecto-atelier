"""Elimina la tabla local de tendencias: se leen desde la API."""

from django.db import migrations


class Migration(migrations.Migration):

    dependencies = [
        ('tendencias', '0001_initial'),
        ('cuentas', '0002_productos_slugs'),
    ]

    operations = [
        migrations.DeleteModel(name='Tendencia'),
    ]
