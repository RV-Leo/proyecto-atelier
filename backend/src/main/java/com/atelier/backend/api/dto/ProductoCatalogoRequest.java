package com.atelier.backend.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductoCatalogoRequest(
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 140) String slug,
        @NotBlank String descripcion,
        @NotBlank @Size(max = 10) String tipo,
        @NotNull Long categoriaId,
        @Size(max = 80) String estilo,
        @NotBlank @Size(max = 2) String temporada,
        @Size(max = 60) String color,
        @Size(max = 120) String composicion,
        @NotNull @DecimalMin("0.00") BigDecimal precio,
        @NotNull @Min(0) Integer unidades,
        @Size(max = 255) String imagen,
        Boolean esDestacado,
        Boolean esTendencia,
        Boolean esNuevo) {
}
