package com.atelier.backend.ia;

import java.util.ArrayList;
import java.util.List;

/**
 * Cadena de generadores de imagenes: intenta cada proveedor en orden.
 *
 * <p>El primero que devuelve una imagen gana. Si falla, se pasa al siguiente,
 * de modo que la falta de saldo o una caida puntual no dejan al disenador sin
 * propuestas. La lista de fallos se acumula para dar un mensaje util cuando
 * todos fallan.
 *
 * <p>Los proveedores que no admiten edicion lanzan
 * {@link IaNoDisponibleException} a traves del metodo por defecto de
 * {@link GeneradorImagenes}; la cadena lo trata como un fallo mas y continua.
 */
public class GeneradorImagenesCadena implements GeneradorImagenes {

    private final List<GeneradorImagenes> proveedores;

    public GeneradorImagenesCadena(List<GeneradorImagenes> proveedores) {
        if (proveedores == null || proveedores.isEmpty()) {
            throw new IllegalArgumentException(
                    "La cadena de imagenes necesita al menos un proveedor.");
        }
        this.proveedores = List.copyOf(proveedores);
    }

    @Override
    public List<ClienteIa.ImagenGenerada> generar(String prompt, int cantidad) {
        List<String> fallos = new ArrayList<>();
        for (GeneradorImagenes proveedor : proveedores) {
            try {
                return proveedor.generar(prompt, cantidad);
            } catch (RuntimeException error) {
                fallos.add(describir(proveedor, error));
            }
        }
        throw new IaNoDisponibleException(
                "Ningun proveedor pudo generar la imagen. " + String.join(" | ", fallos));
    }

    @Override
    public ClienteIa.ImagenGenerada editar(String prompt, byte[] imagen, String contentType) {
        List<String> fallos = new ArrayList<>();
        for (GeneradorImagenes proveedor : proveedores) {
            try {
                return proveedor.editar(prompt, imagen, contentType);
            } catch (RuntimeException error) {
                fallos.add(describir(proveedor, error));
            }
        }
        throw new IaNoDisponibleException(
                "Ningun proveedor pudo editar la imagen. " + String.join(" | ", fallos));
    }

    private String describir(GeneradorImagenes proveedor, RuntimeException error) {
        String detalle = error.getMessage();
        if (detalle == null || detalle.isBlank()) {
            detalle = error.getClass().getSimpleName();
        }
        return proveedor.getClass().getSimpleName() + ": " + detalle;
    }
}
