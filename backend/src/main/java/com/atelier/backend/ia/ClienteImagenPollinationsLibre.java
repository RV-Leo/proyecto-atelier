package com.atelier.backend.ia;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Generador gratuito de Pollinations ({@code GET /prompt/...}).
 *
 * <p>No usa clave ni saldo: devuelve directamente los bytes de la imagen. Es el
 * segundo nivel de la cadena y solo cubre generacion, no edicion.
 */
public class ClienteImagenPollinationsLibre implements GeneradorImagenes {

    private static final int MAX_CANTIDAD = 4;
    private static final String URL_BASE = "https://image.pollinations.ai";
    private static final String RUTA_PROMPT = "/prompt/";

    private final GuardadorImagenes guardador;
    private final RestClient rest;

    public ClienteImagenPollinationsLibre(
            GuardadorImagenes guardador,
            RestClient.Builder builder,
            int timeoutSegundos) {
        this.guardador = guardador;
        RestClient.Builder configurado = builder.baseUrl(URL_BASE);
        if (timeoutSegundos > 0) {
            Duration espera = Duration.ofSeconds(timeoutSegundos);
            SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
            fabrica.setConnectTimeout(espera);
            fabrica.setReadTimeout(espera);
            configurado.requestFactory(fabrica);
        }
        this.rest = configurado.build();
    }

    @Override
    public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
        int pedidas = Math.max(1, Math.min(cantidad, MAX_CANTIDAD));
        List<ClienteIa.ImagenGenerada> resultado = new ArrayList<>();
        try {
            String texto = URLEncoder.encode(prompt, StandardCharsets.UTF_8);
            for (int i = 0; i < pedidas; i++) {
                String ruta = RUTA_PROMPT + texto
                        + "?width=1024&height=1024&nologo=true&seed="
                        + ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
                byte[] bytes = rest.get().uri(URI.create(URL_BASE + ruta))
                        .accept(MediaType.IMAGE_JPEG, MediaType.IMAGE_PNG, MediaType.ALL)
                        .retrieve().body(byte[].class);
                if (bytes != null && bytes.length > 0) {
                    resultado.add(new ClienteIa.ImagenGenerada(guardador.guardar(bytes), prompt));
                }
            }
        } catch (RestClientException | IllegalArgumentException error) {
            throw new IaNoDisponibleException(
                    "Pollinations gratuito no pudo generar la imagen.", error);
        }
        if (resultado.isEmpty()) {
            throw new IaNoDisponibleException(
                    "Pollinations gratuito respondio sin imagenes utilizables.");
        }
        return resultado;
    }
}
