package com.atelier.backend.ia;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Sube imágenes desde Spring a un bucket público persistente de Supabase Storage. */
@Component
public class SupabaseStorageClient {
    private final RestClient http;
    private final String url;
    private final String bucket;
    private final String secretKey;

    public SupabaseStorageClient(
            RestClient.Builder builder,
            @Value("${atelier.supabase.url}") String url,
            @Value("${atelier.supabase.storage-bucket}") String bucket,
            @Value("${atelier.supabase.secret-key:}") String secretKey) {
        this.http = builder.build();
        this.url = url.replaceAll("/+$", "");
        this.bucket = bucket;
        this.secretKey = secretKey;
    }

    public String guardar(byte[] bytes, String contentType, String ruta) {
        if (!configurado()) {
            throw new IaNoDisponibleException(
                    "La generación requiere SUPABASE_SERVICE_ROLE_KEY para guardar imágenes compartidas.");
        }
        asegurarBucket();
        String path = ruta.replaceFirst("^/+", "");
        String bucketPath = codificar(bucket) + "/" + codificarRuta(path);
        try {
            http.post().uri(url + "/storage/v1/object/" + bucketPath)
                    .headers(this::agregarCredenciales)
                    .header("x-upsert", "true")
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(bytes).retrieve().toBodilessEntity();
        } catch (RestClientResponseException error) {
            throw new IaNoDisponibleException("Supabase Storage rechazó la imagen (HTTP "
                    + error.getStatusCode().value() + "). Revisa el bucket y su configuración.", error);
        } catch (RuntimeException error) {
            if (error instanceof IaNoDisponibleException ia) throw ia;
            throw new IaNoDisponibleException("No se pudo guardar la imagen en Supabase Storage.", error);
        }
        return url + "/storage/v1/object/public/" + bucketPath;
    }

    /** El bucket compartido solo se usa si hay clave privada configurada. */
    public boolean configurado() {
        return secretKey != null && !secretKey.isBlank();
    }

    private void asegurarBucket() {
        String bucketUrl = url + "/storage/v1/bucket/" + codificar(bucket);
        try {
            http.get().uri(bucketUrl).headers(this::agregarCredenciales)
                    .retrieve().toBodilessEntity();
            return;
        } catch (RestClientResponseException error) {
            boolean bucketAusente = error.getStatusCode().value() == 404
                    || (error.getStatusCode().value() == 400
                            && error.getResponseBodyAsString().contains("NoSuchBucket"));
            if (!bucketAusente) {
                throw new IaNoDisponibleException("No se pudo consultar el bucket de Supabase Storage.", error);
            }
        }
        try {
            http.post().uri(url + "/storage/v1/bucket")
                    .headers(this::agregarCredenciales)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("id", bucket, "name", bucket, "public", true,
                            "file_size_limit", 10485760,
                            "allowed_mime_types", new String[]{"image/jpeg", "image/png", "image/webp", "image/avif", "image/gif"}))
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException error) {
            throw new IaNoDisponibleException("No se pudo crear el bucket público " + bucket + ".", error);
        }
    }

    private void agregarCredenciales(HttpHeaders headers) {
        headers.set("apikey", secretKey);
        // Las secret keys actuales (sb_secret_) no son JWT y Supabase las
        // rechaza si se envían también como Authorization: Bearer.
        if (!secretKey.startsWith("sb_secret_")) {
            headers.setBearerAuth(secretKey);
        }
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String codificarRuta(String ruta) {
        return java.util.Arrays.stream(ruta.split("/", -1)).map(SupabaseStorageClient::codificar)
                .collect(java.util.stream.Collectors.joining("/"));
    }
}
