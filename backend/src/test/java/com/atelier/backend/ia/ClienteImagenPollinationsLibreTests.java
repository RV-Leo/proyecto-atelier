package com.atelier.backend.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.file.Files;
import java.nio.file.Path;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.atelier.backend.config.IaProperties;

/** Pruebas del segundo nivel: endpoint gratuito de Pollinations. */
class ClienteImagenPollinationsLibreTests {

    /** Firma magica de un JPEG. */
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};

    @TempDir
    Path carpetaTemporal;

    @Test
    void descargaLaImagenYLaGuardaEnDisco() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        ClienteImagenPollinationsLibre cliente = cliente(builder);

        servidor.expect(requestTo(Matchers.startsWith(
                        "https://image.pollinations.ai/prompt/")))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JPEG, MediaType.IMAGE_JPEG));

        ClienteIa.ImagenGenerada imagen = cliente.generar("un vestido de lino", 1).get(0);

        assertTrue(imagen.url().startsWith("/imagenes/"), imagen.url());
        Path guardada = carpetaTemporal.resolve(imagen.url().substring("/imagenes/".length()));
        assertTrue(Files.exists(guardada), "el archivo debe existir en disco");
        assertTrue(guardada.toString().endsWith(".jpg"));
        assertEquals(JPEG.length, archivo(guardada).length);
        servidor.verify();
    }

    @Test
    void rechazaUnaRespuestaVacia() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        ClienteImagenPollinationsLibre cliente = cliente(builder);

        servidor.expect(requestTo(Matchers.startsWith(
                        "https://image.pollinations.ai/prompt/")))
                .andRespond(withSuccess(new byte[0], MediaType.IMAGE_JPEG));

        assertThrows(IaNoDisponibleException.class,
                () -> cliente.generar("una blusa", 1));
    }

    @Test
    void convierteLosErroresDelServidorEnExcepcionPropia() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        ClienteImagenPollinationsLibre cliente = cliente(builder);

        servidor.expect(requestTo(Matchers.startsWith(
                        "https://image.pollinations.ai/prompt/")))
                .andRespond(withServerError());

        assertThrows(IaNoDisponibleException.class,
                () -> cliente.generar("una blusa", 1));
    }

    private ClienteImagenPollinationsLibre cliente(RestClient.Builder builder) {
        return new ClienteImagenPollinationsLibre(
                new GuardadorImagenes(new AlmacenamientoTemporal(carpetaTemporal)), builder, 0);
    }

    private byte[] archivo(Path ruta) {
        try {
            return Files.readAllBytes(ruta);
        } catch (java.io.IOException error) {
            throw new IllegalStateException(error);
        }
    }
}
