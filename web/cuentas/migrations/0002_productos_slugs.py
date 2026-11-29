"""Favoritos y colecciones guardan slugs de la API, no filas del catálogo local."""

from django.db import migrations, models


def copiar_a_slugs(apps, schema_editor):
    Coleccion = apps.get_model('cuentas', 'Coleccion')
    Favorito = apps.get_model('cuentas', 'Favorito')
    Producto = apps.get_model('catalogo', 'Producto')

    slugs = dict(Producto.objects.values_list('id', 'slug'))
    for favorito in Favorito.objects.all():
        slug = slugs.get(favorito.producto_id)
        if slug:
            favorito.producto_slug = slug
            favorito.save(update_fields=['producto_slug'])
        else:
            # Producto de relleno que nunca existió en Supabase: no es auditable.
            favorito.delete()

    for coleccion in Coleccion.objects.all():
        coleccion.productos_slugs = [
            slugs[producto_id] for producto_id in
            coleccion.productos.values_list('id', flat=True) if producto_id in slugs
        ]
        coleccion.save(update_fields=['productos_slugs'])


def sin_reverso(apps, schema_editor):
    """No se puede reconstruir el catálogo local borrado; no hay rollback."""
    pass


class Migration(migrations.Migration):

    dependencies = [
        ('cuentas', '0001_initial'),
        ('catalogo', '0001_initial'),
    ]

    operations = [
        migrations.AddField(
            model_name='coleccion',
            name='productos_slugs',
            field=models.JSONField(
                blank=True, default=list, verbose_name='prendas guardadas (slugs de la API)'
            ),
        ),
        migrations.AddField(
            model_name='favorito',
            name='producto_slug',
            field=models.SlugField(default='', max_length=140, verbose_name='slug de la prenda en la API'),
            preserve_default=False,
        ),
        migrations.RunPython(copiar_a_slugs, sin_reverso),
        migrations.RemoveConstraint(
            model_name='favorito', name='uniq_favorito_usuario_producto'
        ),
        migrations.AddConstraint(
            model_name='favorito',
            constraint=models.UniqueConstraint(
                fields=('usuario', 'producto_slug'), name='uniq_favorito_usuario_producto'
            ),
        ),
        migrations.RemoveField(model_name='favorito', name='producto'),
        migrations.RemoveField(model_name='coleccion', name='productos'),
    ]
