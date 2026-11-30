package com.atelier.backend.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.atelier.backend.dominio.ProductoCatalogo;

public record ProductoCatalogoResponse(
        Long id, String nombre, String slug, String descripcion, String tipo,
        CategoriaCatalogoResponse categoria, String estilo, String temporada,
        String color, String composicion, BigDecimal precio, Integer unidades,
        String imagen, boolean esDestacado, boolean esTendencia, boolean esNuevo,
        Instant creado, Instant actualizado) {

    public static ProductoCatalogoResponse desde(ProductoCatalogo p) {
        return new ProductoCatalogoResponse(
                p.getId(), p.getNombre(), p.getSlug(), p.getDescripcion(), p.getTipo(),
                CategoriaCatalogoResponse.desde(p.getCategoria()), p.getEstilo(),
                p.getTemporada(), p.getColor(), p.getComposicion(), p.getPrecio(),
                p.getUnidades(), p.getImagen(), p.isDestacado(), p.isTendencia(),
                p.isNuevo(), p.getCreadoEn(), p.getActualizadoEn());
    }
}
