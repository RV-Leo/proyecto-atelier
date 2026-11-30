package com.atelier.backend.ia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.web.client.RestClient;

/**
 * Supabase Storage simulado para pruebas.
 *
 * <p>Escribe los bytes en un directorio temporal y devuelve una ruta
 * {@code /imagenes/...}, de modo que los tests puedan comprobar el formato
 * detectado sin depender de la red ni de credenciales reales.
 */
final class AlmacenamientoTemporal extends SupabaseStorageClient {

    private final Path raiz;

    AlmacenamientoTemporal(Path raiz) {
        super(RestClient.builder(), "https://storage.test", "atelier-media", "clave-de-prueba");
        this.raiz = raiz;
    }

    @Override
    public String guardar(byte[] bytes, String contentType, String ruta) {
        try {
            Path destino = raiz.resolve(ruta);
            Files.createDirectories(destino.getParent());
            Files.write(destino, bytes);
        } catch (IOException error) {
            throw new IllegalStateException("No se pudo escribir la imagen de prueba", error);
        }
        return "/imagenes/" + ruta;
    }
}
