package com.atelier.backend.ia;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.atelier.backend.config.HordeProperties;

/**
 * Generador gratuito de AI Horde.
 *
 * <p>AI Horde funciona por trabajos asincronos: se envia la solicitud, se
 * consulta el estado hasta que termina y despues se descargan las imagenes.
 * Es el tercer nivel de la cadena y el unico respaldo que tambien permite
 * editar, mediante {@code img2img}.
 *
 * <p>La clave anonima {@code 0000000000} no requiere registro, pero la cola
 * puede tardar varios minutos en horas de mucha demanda.
 */
public class ClienteImagenHorde implements GeneradorImagenes {

    private static final int MAX_CANTIDAD = 1;
    /** 576x576 es el maximo que acepta la clave anonima sin kudos previos. */
    private static final int ANCHO = 576;
    private static final int ALTO = 576;
    private static final long ESPERA_ENTRE_CONSULTAS_MS = 3000L;
    private static final String CLAVE_ANONIMA = "0000000000";
    private static final String AGENTE = "atelier-backend:1.0:atelier";

    private final HordeProperties propiedades;
    private final GuardadorImagenes guardador;
    private final RestClient rest;
    private final long esperaEntreConsultasMs;

    public ClienteImagenHorde(
            HordeProperties propiedades,
            GuardadorImagenes guardador,
            RestClient.Builder builder) {
        this(propiedades, guardador, builder, 60, ESPERA_ENTRE_CONSULTAS_MS);
    }

    /** Variante para pruebas: permite no esperar entre consultas. */
    ClienteImagenHorde(
            HordeProperties propiedades,
            GuardadorImagenes guardador,
            RestClient.Builder builder,
            long esperaEntreConsultasMs) {
        this(propiedades, guardador, builder, 60, esperaEntreConsultasMs);
    }

    /**
     * Variante completa. Con {@code timeoutHttpSegundos} en cero no se fija
     * fabrica HTTP, lo que permite interceptar las llamadas en las pruebas.
     */
    ClienteImagenHorde(
            HordeProperties propiedades,
            GuardadorImagenes guardador,
            RestClient.Builder builder,
            int timeoutHttpSegundos,
            long esperaEntreConsultasMs) {
        this.propiedades = propiedades;
        this.guardador = guardador;
        this.esperaEntreConsultasMs = Math.max(0L, esperaEntreConsultasMs);

        RestClient.Builder configurado = builder.baseUrl(propiedades.url());
        if (timeoutHttpSegundos > 0) {
            Duration espera = Duration.ofSeconds(timeoutHttpSegundos);
            SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
            fabrica.setConnectTimeout(espera);
            fabrica.setReadTimeout(espera);
            configurado.requestFactory(fabrica);
        }
        this.rest = configurado.build();
    }

    @Override
    public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
        return solicitar(prompt, Math.max(1, Math.min(cantidad, MAX_CANTIDAD)), null);
    }

    @Override
    public ClienteIa.ImagenGenerada editar(String prompt, byte[] imagen, String contentType) {
        if (imagen == null || imagen.length == 0) {
            throw new IaNoDisponibleException("La imagen de referencia esta vacia.");
        }
        List<ClienteIa.ImagenGenerada> resultado = solicitar(
                prompt, 1, Base64.getEncoder().encodeToString(imagen));
        return resultado.get(0);
    }

    private List<ClienteIa.ImagenGenerada> solicitar(
            String prompt, int cantidad, String fuenteBase64) {
        Map<String, Object> parametros = new LinkedHashMap<>();
        parametros.put("width", ANCHO);
        parametros.put("height", ALTO);
        parametros.put("steps", Math.max(1, propiedades.pasos()));
        parametros.put("n", cantidad);
        parametros.put("sampler_name", "k_euler");
        if (fuenteBase64 != null) {
            parametros.put("source_image", fuenteBase64);
            parametros.put("source_processing", "img2img");
            parametros.put("denoising_strength", 0.65);
        }

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("prompt", prompt);
        cuerpo.put("params", parametros);
        cuerpo.put("models", List.of(propiedades.modelo()));
        cuerpo.put("r2", true);
        cuerpo.put("nsfw", false);

        String id = enviar(cuerpo);
        try {
            esperar(id);
            return descargar(id, prompt);
        } finally {
            cancelar(id);
        }
    }

    private String enviar(Map<String, Object> cuerpo) {
        try {
            Map<?, ?> respuesta = rest.post().uri("/generate/async")
                    .header("apikey", clave())
                    .header("Client-Agent", AGENTE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve().body(Map.class);
            if (respuesta == null || !(respuesta.get("id") instanceof String id) || id.isBlank()) {
                throw new IaNoDisponibleException("AI Horde no devolvio un identificador de trabajo.");
            }
            return id;
        } catch (RestClientException error) {
            throw new IaNoDisponibleException("AI Horde no acepto la solicitud.", error);
        }
    }

    private void esperar(String id) {
        long limite = System.currentTimeMillis()
                + Math.max(1, propiedades.esperaMaximaSegundos()) * 1000L;
        try {
            while (System.currentTimeMillis() < limite) {
                Map<?, ?> estado = rest.get().uri("/generate/check/" + id)
                        .header("apikey", clave())
                        .header("Client-Agent", AGENTE)
                        .retrieve().body(Map.class);
                if (estado != null && Boolean.TRUE.equals(estado.get("done"))) {
                    return;
                }
                if (esperaEntreConsultasMs > 0) {
                    Thread.sleep(esperaEntreConsultasMs);
                }
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IaNoDisponibleException("Se interrumpio la espera de AI Horde.", error);
        } catch (RestClientException error) {
            throw new IaNoDisponibleException("AI Horde no respondio mientras generaba.", error);
        }
        throw new IaNoDisponibleException(
                "AI Horde no termino dentro del tiempo configurado.");
    }

    private List<ClienteIa.ImagenGenerada> descargar(String id, String prompt) {
        List<ClienteIa.ImagenGenerada> resultado = new ArrayList<>();
        try {
            Map<?, ?> estado = rest.get().uri("/generate/status/" + id)
                    .header("apikey", clave())
                    .header("Client-Agent", AGENTE)
                    .retrieve().body(Map.class);
            if (estado == null || !(estado.get("generations") instanceof List<?> generaciones)) {
                throw new IaNoDisponibleException("AI Horde no devolvio imagenes.");
            }
            for (Object elemento : generaciones) {
                if (elemento instanceof Map<?, ?> generacion
                        && generacion.get("img") instanceof String referencia
                        && !referencia.isBlank()) {
                    byte[] bytes = descargarBytes(referencia);
                    if (bytes != null && bytes.length > 0) {
                        resultado.add(new ClienteIa.ImagenGenerada(
                                guardador.guardar(bytes), prompt));
                    }
                }
            }
        } catch (RestClientException error) {
            throw new IaNoDisponibleException(
                    "AI Horde no devolvio las imagenes generadas.", error);
        }
        if (resultado.isEmpty()) {
            throw new IaNoDisponibleException("AI Horde respondio sin imagenes utilizables.");
        }
        return resultado;
    }

    /** Acepta tanto una URL firmada como un data URI en base64. */
    private byte[] descargarBytes(String referencia) {
        if (referencia.startsWith("data:")) {
            int coma = referencia.indexOf(',');
            if (coma < 0) {
                throw new IaNoDisponibleException(
                        "AI Horde devolvio una imagen en formato desconocido.");
            }
            return Base64.getDecoder().decode(referencia.substring(coma + 1));
        }
        return rest.get().uri(URI.create(referencia)).retrieve().body(byte[].class);
    }

    /** Cancelar es best-effort: si el trabajo ya termino, no importa. */
    private void cancelar(String id) {
        try {
            rest.delete().uri("/generate/status/" + id)
                    .header("apikey", clave())
                    .header("Client-Agent", AGENTE)
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException ignorado) {
            // Nada que hacer: la imagen ya esta descargada o el trabajo expiro.
        }
    }

    private String clave() {
        String configurada = propiedades.apiKey();
        return configurada == null || configurada.isBlank() ? CLAVE_ANONIMA : configurada;
    }
}
