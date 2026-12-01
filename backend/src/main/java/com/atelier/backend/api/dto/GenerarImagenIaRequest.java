package com.atelier.backend.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Solicitud para generar una sola imagen en cada pedido. */
public record GenerarImagenIaRequest(
        @NotBlank(message = "el prompt es obligatorio")
        @Size(max = 2000, message = "el prompt no puede superar 2000 caracteres")
        String prompt,
        @Min(value = 1, message = "la cantidad mínima es 1")
        @Max(value = 1, message = "se genera una sola imagen por pedido")
        Integer cantidad) {

    /** Cantidad efectiva cuando el cliente no envía el campo. */
    public int cantidadEfectiva() {
        return cantidad == null ? 1 : cantidad;
    }
}
