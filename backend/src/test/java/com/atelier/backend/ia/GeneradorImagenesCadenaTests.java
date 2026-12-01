package com.atelier.backend.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Pruebas de la cadena de respaldo de imagenes. */
class GeneradorImagenesCadenaTests {

    @Test
    void usaElSiguienteProveedorCuandoElPrimeroFalla() {
        GeneradorImagenes sinSaldo = new GeneradorImagenes() {
            @Override
            public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
                throw new IaNoDisponibleException("sin saldo");
            }
        };
        GeneradorImagenes gratuito = new GeneradorImagenes() {
            @Override
            public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
                return List.of(new ClienteIa.ImagenGenerada("/imagenes/ok.jpg", prompt));
            }
        };

        GeneradorImagenesCadena cadena =
                new GeneradorImagenesCadena(List.of(sinSaldo, gratuito));

        List<ClienteIa.ImagenGenerada> resultado = cadena.generar("un vestido de lino", 1);

        assertEquals(1, resultado.size());
        assertEquals("/imagenes/ok.jpg", resultado.get(0).url());
    }

    @Test
    void informaTodosLosFallosCuandoNingunProveedorFunciona() {
        GeneradorImagenes sinSaldo = new GeneradorImagenes() {
            @Override
            public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
                throw new IaNoDisponibleException("sin saldo");
            }
        };
        GeneradorImagenes caido = new GeneradorImagenes() {
            @Override
            public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
                throw new IaNoDisponibleException("servicio caido");
            }
        };

        GeneradorImagenesCadena cadena =
                new GeneradorImagenesCadena(List.of(sinSaldo, caido));

        IaNoDisponibleException error = assertThrows(
                IaNoDisponibleException.class,
                () -> cadena.generar("un vestido", 1));

        assertTrue(error.getMessage().contains("sin saldo"), error.getMessage());
        assertTrue(error.getMessage().contains("servicio caido"), error.getMessage());
    }

    @Test
    void editarSaltaAlProveedorQueSiAdmiteEdicion() {
        GeneradorImagenes soloGenera = new GeneradorImagenes() {
            @Override
            public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
                throw new IaNoDisponibleException("no genera en esta prueba");
            }
        };
        GeneradorImagenes conEdicion = new GeneradorImagenes() {
            @Override
            public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
                throw new IaNoDisponibleException("sin saldo");
            }

            @Override
            public ClienteIa.ImagenGenerada editar(
                    String prompt, byte[] imagen, String contentType) {
                return new ClienteIa.ImagenGenerada("/imagenes/editada.jpg", prompt);
            }
        };

        GeneradorImagenesCadena cadena =
                new GeneradorImagenesCadena(List.of(soloGenera, conEdicion));

        ClienteIa.ImagenGenerada resultado =
                cadena.editar("cambia el color", new byte[] {1, 2, 3}, "image/png");

        assertEquals("/imagenes/editada.jpg", resultado.url());
    }
}
