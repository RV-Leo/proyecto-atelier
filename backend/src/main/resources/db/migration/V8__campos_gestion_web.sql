-- Campos usados por el panel de gestión web, ahora persistidos en Spring/Supabase.
-- Migración aditiva: no elimina ni transforma los datos existentes.
ALTER TABLE material
    ADD COLUMN slug VARCHAR(140),
    ADD COLUMN composicion VARCHAR(120),
    ADD COLUMN tipo_tela VARCHAR(80),
    ADD COLUMN ubicacion VARCHAR(80);

UPDATE material SET slug = 'material-' || id WHERE slug IS NULL;
ALTER TABLE material ALTER COLUMN slug SET NOT NULL;
CREATE UNIQUE INDEX ux_material_slug ON material (slug);

ALTER TABLE tendencia
    ADD COLUMN slug VARCHAR(120) NOT NULL DEFAULT '',
    ADD COLUMN tipo VARCHAR(12) NOT NULL DEFAULT 'ESTILO',
    ADD COLUMN temporada VARCHAR(60) NOT NULL DEFAULT '',
    ADD COLUMN color VARCHAR(20) NOT NULL DEFAULT '',
    ADD COLUMN popularidad INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN activa BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN orden INTEGER NOT NULL DEFAULT 0;

UPDATE tendencia SET slug = 'tendencia-' || id WHERE slug = '';
CREATE UNIQUE INDEX ux_tendencia_slug ON tendencia (slug);

ALTER TABLE tendencia ADD CONSTRAINT ck_tendencia_tipo_web
    CHECK (tipo IN ('COLOR', 'TELA', 'ESTILO', 'PRENDA', 'TEMPORADA'));
