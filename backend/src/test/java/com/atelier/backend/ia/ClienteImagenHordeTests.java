package com.atelier.backend.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.file.Files;
import java.nio.file.Path;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.atelier.backend.config.HordeProperties;
import com.atelier.backend.config.IaProperties;

/** Pruebas del tercer nivel: AI Horde, gratuito y con edicion img2img. */
class ClienteImagenHordeTests {

    private static final String BASE = "https://horde.test/api/v2";
    private static final String JOB = BASE + "/generate/async";
    private static final String CHECK = BASE + "/generate/check/job-1";
    private static final String STATUS = BASE + "/generate/status/job-1";
    private static final String IMAGEN = "https://cdn.test/generada.jpg";

    /** Firma magica de un JPEG. */
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};

    @TempDir
    Path carpetaTemporal;

    @Test
    void enviaElTrabajoEsperaYDescargaLaImagen() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        ClienteImagenHorde cliente = cliente(builder);

        esperarTrabajoCompleto(servidor);

        ClienteIa.ImagenGenerada imagen = cliente.generar("un vestido azul", 1).get(0);

        assertTrue(imagen.url().startsWith("/imagenes/"), imagen.url());
        Path guardada = carpetaTemporal.resolve(imagen.url().substring("/imagenes/".length()));
        assertTrue(Files.exists(guardada), "la imagen descargada debe quedar en disco");
        servidor.verify();
    }

    @Test
    void laEdicionViajaComoImg2img() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        ClienteImagenHorde cliente = cliente(builder);

        servidor.expect(requestTo(JOB))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(Matchers.containsString("\"source_image\"")))
                .andExpect(content().string(Matchers.containsString("\"img2img\"")))
                .andRespond(conIdDeTrabajo());
        servidor.expect(requestTo(CHECK))
                .andRespond(withSuccess("{\"done\":true}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(STATUS))
                .andRespond(withSuccess(
                        "{\"generations\":[{\"img\":\"" + IMAGEN + "\"}]}",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(IMAGEN))
                .andRespond(withSuccess(JPEG, MediaType.IMAGE_JPEG));
        servidor.expect(requestTo(STATUS))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess());

        ClienteIa.ImagenGenerada imagen =
                cliente.editar("cambia el color a verde", JPEG, "image/jpeg");

        assertTrue(imagen.url().startsWith("/imagenes/"), imagen.url());
        servidor.verify();
    }

    private void esperarTrabajoCompleto(MockRestServiceServer servidor) {
        servidor.expect(requestTo(JOB))
                .andExpect(method(HttpMethod.POST))
                .andRespond(conIdDeTrabajo());
        servidor.expect(requestTo(CHECK))
                .andRespond(withSuccess("{\"done\":true}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(STATUS))
                .andRespond(withSuccess(
                        "{\"generations\":[{\"img\":\"" + IMAGEN + "\"}]}",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(IMAGEN))
                .andRespond(withSuccess(JPEG, MediaType.IMAGE_JPEG));
        servidor.expect(requestTo(STATUS))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess());
    }

    private org.springframework.test.web.client.ResponseCreator conIdDeTrabajo() {
        return withStatus(HttpStatus.ACCEPTED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"id\":\"job-1\"}");
    }

    private ClienteImagenHorde cliente(RestClient.Builder builder) {
        HordeProperties horde = new HordeProperties(BASE, "", "stable_diffusion", 20, 5);
        return new ClienteImagenHorde(
                horde, new GuardadorImagenes(new AlmacenamientoTemporal(carpetaTemporal)), builder, 0, 0);
    }
}
