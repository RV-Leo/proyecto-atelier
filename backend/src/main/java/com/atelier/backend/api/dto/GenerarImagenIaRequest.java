package com.atelier.backend.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Solicitud para generar una única imagen en cada pedido. */
public record GenerarImagenIaRequest(
        @NotBlank @Size(max = 4000) String prompt,
        @NotNull @Min(1) @Max(1) Integer cantidad) {
}
