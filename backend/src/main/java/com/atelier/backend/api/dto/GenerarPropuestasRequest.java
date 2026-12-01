package com.atelier.backend.api.dto;

/**
 * Petición para generar propuestas de imagen de una prenda.
 *
 * @param cantidad propuesta opcional; se conserva por compatibilidad y se limita a una
 */
public record GenerarPropuestasRequest(Integer cantidad) {

    /** Cuántas imágenes pedir si quien llama no lo indica. */
    public static final int CANTIDAD_DEFECTO = 1;

    public int cantidadEfectiva() {
        if (cantidad == null) {
            return CANTIDAD_DEFECTO;
        }
        return 1;
    }
}
