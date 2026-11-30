package com.atelier.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaCatalogoRequest(
        @NotBlank @Size(max = 80) String nombre,
        @Size(max = 90) String slug,
        String descripcion,
        Integer orden) {
}
