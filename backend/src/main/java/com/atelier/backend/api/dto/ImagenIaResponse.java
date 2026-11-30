package com.atelier.backend.api.dto;

/**
 * Imagen generada y prompt que la produjo.
 *
 * <p>Los nombres de los campos coinciden con los que ya consume la web
 * ({@code imagenUrl}, {@code promptUsado}).
 */
public record ImagenIaResponse(String imagenUrl, String promptUsado) {
}
