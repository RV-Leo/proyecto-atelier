-- Acceso requerido por el panel admin de la app móvil.
-- Revisa el SQL antes de ejecutarlo. No crea tablas ni modifica filas.
-- Los productos y categorías siguen siendo de lectura pública para el catálogo.

grant usage on schema public to anon, authenticated;
grant select on table public.catalogo_producto, public.catalogo_categoria to anon, authenticated;
grant insert, delete on table public.catalogo_producto to authenticated;
grant update (nombre, descripcion, precio, unidades, color, es_destacado, es_tendencia, es_nuevo)
    on table public.catalogo_producto to authenticated;
grant select, insert on table public.core_eventoauditoria to authenticated;

do $$
declare
    catalogo_id_sequence text;
begin
    catalogo_id_sequence := pg_get_serial_sequence('public.catalogo_producto', 'id');
    if catalogo_id_sequence is not null then
        execute format('grant usage, select on sequence %s to authenticated', catalogo_id_sequence);
    end if;
end $$;

alter table public.catalogo_producto enable row level security;
alter table public.core_eventoauditoria enable row level security;

drop policy if exists "atelier_public_catalog_read" on public.catalogo_producto;
create policy "atelier_public_catalog_read"
    on public.catalogo_producto for select to anon, authenticated
    using (true);

drop policy if exists "atelier_admin_catalog_insert" on public.catalogo_producto;
create policy "atelier_admin_catalog_insert"
    on public.catalogo_producto for insert to authenticated
    with check (
        (select auth.jwt() -> 'app_metadata' ->> 'role') = 'admin'
        or (
            (select auth.jwt() ->> 'iss') = 'https://securetoken.google.com/atelier-bcf9f'
            and (select auth.jwt() ->> 'aud') = 'atelier-bcf9f'
            and lower((select auth.jwt() ->> 'email')) = 'admin1@admin.com'
            and (select auth.jwt() ->> 'admin') = 'true'
        )
    );

drop policy if exists "atelier_admin_catalog_update" on public.catalogo_producto;
create policy "atelier_admin_catalog_update"
    on public.catalogo_producto for update to authenticated
    using (
        (select auth.jwt() -> 'app_metadata' ->> 'role') = 'admin'
        or (
            (select auth.jwt() ->> 'iss') = 'https://securetoken.google.com/atelier-bcf9f'
            and (select auth.jwt() ->> 'aud') = 'atelier-bcf9f'
            and lower((select auth.jwt() ->> 'email')) = 'admin1@admin.com'
            and (select auth.jwt() ->> 'admin') = 'true'
        )
    )
    with check (
        (select auth.jwt() -> 'app_metadata' ->> 'role') = 'admin'
        or (
            (select auth.jwt() ->> 'iss') = 'https://securetoken.google.com/atelier-bcf9f'
            and (select auth.jwt() ->> 'aud') = 'atelier-bcf9f'
            and lower((select auth.jwt() ->> 'email')) = 'admin1@admin.com'
            and (select auth.jwt() ->> 'admin') = 'true'
        )
    );

drop policy if exists "atelier_admin_catalog_delete" on public.catalogo_producto;
create policy "atelier_admin_catalog_delete"
    on public.catalogo_producto for delete to authenticated
    using (
        (select auth.jwt() -> 'app_metadata' ->> 'role') = 'admin'
        or (
            (select auth.jwt() ->> 'iss') = 'https://securetoken.google.com/atelier-bcf9f'
            and (select auth.jwt() ->> 'aud') = 'atelier-bcf9f'
            and lower((select auth.jwt() ->> 'email')) = 'admin1@admin.com'
            and (select auth.jwt() ->> 'admin') = 'true'
        )
    );

drop policy if exists "atelier_admin_audit_read" on public.core_eventoauditoria;
create policy "atelier_admin_audit_read"
    on public.core_eventoauditoria for select to authenticated
    using (
        (select auth.jwt() -> 'app_metadata' ->> 'role') = 'admin'
        or (
            (select auth.jwt() ->> 'iss') = 'https://securetoken.google.com/atelier-bcf9f'
            and (select auth.jwt() ->> 'aud') = 'atelier-bcf9f'
            and lower((select auth.jwt() ->> 'email')) = 'admin1@admin.com'
            and (select auth.jwt() ->> 'admin') = 'true'
        )
    );

-- El evento registra historial solo para administradores de este proyecto.
drop policy if exists "atelier_admin_audit_insert" on public.core_eventoauditoria;
create policy "atelier_admin_audit_insert"
    on public.core_eventoauditoria for insert to authenticated
    with check (
        (select auth.jwt() -> 'app_metadata' ->> 'role') = 'admin'
        or (
            (select auth.jwt() ->> 'iss') = 'https://securetoken.google.com/atelier-bcf9f'
            and (select auth.jwt() ->> 'aud') = 'atelier-bcf9f'
            and lower((select auth.jwt() ->> 'email')) = 'admin1@admin.com'
            and (select auth.jwt() ->> 'admin') = 'true'
        )
    );

-- La estructura inspeccionada no incluye tabla de pedidos. Este script no la crea.
