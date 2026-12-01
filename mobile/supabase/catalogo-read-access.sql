-- Ejecutar en Supabase > SQL Editor.
-- Da lectura pública únicamente al catálogo de productos y sus categorías.
-- No crea tablas ni modifica los registros.

grant usage on schema public to anon, authenticated;
grant select on table public.catalogo_producto to anon, authenticated;
grant select on table public.catalogo_categoria to anon, authenticated;

alter table public.catalogo_producto enable row level security;
alter table public.catalogo_categoria enable row level security;

drop policy if exists "app_atelier_catalogo_producto_read" on public.catalogo_producto;
create policy "app_atelier_catalogo_producto_read"
    on public.catalogo_producto
    for select
    to anon, authenticated
    using (true);

drop policy if exists "app_atelier_catalogo_categoria_read" on public.catalogo_categoria;
create policy "app_atelier_catalogo_categoria_read"
    on public.catalogo_categoria
    for select
    to anon, authenticated
    using (true);

-- Las fotos de web/media/productos viven en el bucket público atelier-media.
-- Las filas de catalogo_producto.imagen guardan rutas como productos/archivo.jpg.
insert into storage.buckets (id, name, public)
values ('atelier-media', 'atelier-media', true)
on conflict (id) do update set public = true;

drop policy if exists "app_atelier_productos_image_read" on storage.objects;
create policy "app_atelier_productos_image_read"
    on storage.objects
    for select
    to anon, authenticated
    using (bucket_id = 'atelier-media');
