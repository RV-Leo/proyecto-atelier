package com.atelier.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/**
 * Configuracion del respaldo gratuito AI Horde.
 *
 * <p>AI Horde es una red colaborativa de GPUs. La clave anonima
 * {@code 0000000000} funciona sin registro ni tarjeta, a cambio de una cola
 * de menor prioridad.
 *
 * @param url base de la API, normalmente {@code https://aihorde.net/api/v2}.
 * @param apiKey clave de AI Horde; vacia usa la anonima.
 * @param modelo modelo de difusion a solicitar.
 * @param pasos pasos de muestreo.
 * @param esperaMaximaSegundos cuanto esperar a que el trabajo termine.
 */
@ConfigurationProperties(prefix = "atelier.ia.horde")
public record HordeProperties(
        String url,
        String apiKey,
        String modelo,
        int pasos,
        int esperaMaximaSegundos) {

    @ConstructorBinding
    public HordeProperties {
    }

    /** Solo se usa si hay URL configurada. */
    public boolean habilitada() {
        return url != null && !url.isBlank();
    }
}
