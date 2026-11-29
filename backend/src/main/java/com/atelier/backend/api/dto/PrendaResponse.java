package com.atelier.backend.api.dto;

import java.time.Instant;

import com.atelier.backend.dominio.EstadoPrenda;
import com.atelier.backend.dominio.Prenda;

/** Respuesta con los datos de una prenda. */
public record PrendaResponse(
        Long id,
        String nombre,
        String slug,
        String tipoPrenda,
        String estilo,
        String colores,
        String tela,
        String descripcion,
        EstadoPrenda estado,
        Instant creadoEn,
        Instant actualizadoEn,
        String imagenUrl) {

    public static PrendaResponse desde(Prenda p) {
        return desde(p, null);
    }

    /** Incluye la última propuesta generada para que la web pueda mostrarla. */
    public static PrendaResponse desde(Prenda p, String imagenUrl) {
        return new PrendaResponse(
                p.getId(),
                p.getNombre(),
                p.getSlug(),
                p.getTipoPrenda(),
                p.getEstilo(),
                p.getColores(),
                p.getTela(),
                p.getDescripcion(),
                p.getEstado(),
                p.getCreadoEn(),
                p.getActualizadoEn(),
                imagenUrl);
    }
}
