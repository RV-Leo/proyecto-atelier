package com.atelier.backend.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Petición directa de generación de imágenes, sin prenda asociada.
 *
 * <p>La usan la web y la app móvil para pedir bocetos a partir de un prompt
 * libre. Si {@code cantidad} se omite, se genera una sola imagen.
 *
 * @param prompt   descripción de la imagen que se quiere generar
 * @param cantidad cuántas imágenes pedir; se acota entre 1 y 4
 */
public record GenerarImagenIaRequest(
        @NotBlank(message = "el prompt es obligatorio")
        @Size(max = 2000, message = "el prompt no puede superar 2000 caracteres")
        String prompt,
        @Min(value = 1, message = "la cantidad mínima es 1")
        @Max(value = 4, message = "la cantidad máxima es 4")
        Integer cantidad) {

    /** Cantidad efectiva cuando el cliente no envía el campo. */
    public int cantidadEfectiva() {
        return cantidad == null ? 1 : cantidad;
    }
}
