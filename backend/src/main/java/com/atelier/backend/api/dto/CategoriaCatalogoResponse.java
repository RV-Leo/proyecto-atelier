package com.atelier.backend.api.dto;

import com.atelier.backend.dominio.CategoriaCatalogo;

public record CategoriaCatalogoResponse(Long id, String nombre, String slug, String descripcion, Integer orden) {
    public static CategoriaCatalogoResponse desde(CategoriaCatalogo c) {
        return new CategoriaCatalogoResponse(c.getId(), c.getNombre(), c.getSlug(), c.getDescripcion(), c.getOrden());
    }
}
