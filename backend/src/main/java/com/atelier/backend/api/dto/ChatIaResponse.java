package com.atelier.backend.api.dto;

/** Respuesta y especialista que atendió el turno. */
public record ChatIaResponse(String respuesta, String agente, String estado) {
}
