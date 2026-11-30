package com.atelier.backend.ia;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Base64;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.atelier.backend.config.IaProperties;

/**
 * Guarda las imágenes que devuelve el modelo en el almacenamiento compartido.
 *
 * <p>No todos los proveedores devuelven lo mismo: algunos mandan los bytes en
 * base64 dentro de un JSON, y otros como Pollinations devuelven directamente
 * el archivo (JPEG). Ambos casos acaban aquí, y la extensión se elige mirando
 * las firmas mágicas del archivo para asignar el Content-Type correcto antes
 * de subirlas a Supabase Storage.
 *
 * <p>Si no hay {@code SUPABASE_SERVICE_ROLE_KEY}, las imágenes se guardan en
 * {@code atelier.ia.directorio-imagenes} y se sirven bajo {@code /imagenes/}.
 * Ese modo permite probar la generación sin credenciales, pero solo las ve el
 * equipo donde corre el backend.
 */
@Component
public class GuardadorImagenes {

    private static final Logger log = LoggerFactory.getLogger(GuardadorImagenes.class);

    private final SupabaseStorageClient storage;
    private final Path directorioLocal;
    private final boolean usarDisco;

    @Autowired
    public GuardadorImagenes(SupabaseStorageClient storage, IaProperties propiedades) {
        this.storage = storage;
        String directorio = propiedades.directorioImagenes();
        this.directorioLocal = directorio == null || directorio.isBlank() ? null : Path.of(directorio);
        this.usarDisco = !storage.configurado();
        if (usarDisco) {
            log.warn("SUPABASE_SERVICE_ROLE_KEY no está configurada: las imágenes se guardarán en {} "
                    + "y solo serán visibles en este equipo.", directorioLocal);
        }
    }

    /** Constructor para pruebas: usa directamente el almacenamiento indicado. */
    GuardadorImagenes(SupabaseStorageClient storage) {
        this.storage = storage;
        this.directorioLocal = null;
        this.usarDisco = false;
    }

    public String guardar(String base64) {
        try {
            return guardar(Base64.getDecoder().decode(base64));
        } catch (IllegalArgumentException e) {
            throw new IaNoDisponibleException("No se pudo guardar la imagen generada", e);
        }
    }

    /**
     * Guarda los bytes tal cual, eligiendo la extensión por el formato real.
     *
     * <p>Sin esto, un JPEG servido bajo un nombre {@code .png} llegaría con un
     * Content-Type equivocado.
     */
    public String guardar(byte[] bytes) {
        String extension = extensionDe(bytes);
        String contentType = switch (extension) {
            case "jpg" -> "image/jpeg";
            case "webp" -> "image/webp";
            case "gif" -> "image/gif";
            default -> "image/png";
        };
        String ruta = "disenos/" + LocalDate.now() + "/" + UUID.randomUUID() + "." + extension;
        if (usarDisco) {
            return guardarEnDisco(bytes, ruta);
        }
        return storage.guardar(bytes, contentType, ruta);
    }

    private String guardarEnDisco(byte[] bytes, String ruta) {
        if (directorioLocal == null) {
            throw new IaNoDisponibleException("No hay un directorio local configurado para las imágenes.");
        }
        try {
            Path destino = directorioLocal.resolve(ruta);
            Files.createDirectories(destino.getParent());
            Files.write(destino, bytes);
            return "/imagenes/" + ruta;
        } catch (IOException error) {
            throw new IaNoDisponibleException("No se pudo guardar la imagen en " + directorioLocal + ".", error);
        }
    }

    /** Extensión según las firmas mágicas; png por defecto, como siempre. */
    private String extensionDe(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 4
                && bytes[0] == (byte) 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            return "png";
        }
        if (bytes.length >= 4 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8') {
            return "gif";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return "png";
    }
}
