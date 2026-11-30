package com.atelier.backend.api;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelier.backend.api.dto.CategoriaCatalogoRequest;
import com.atelier.backend.api.dto.CategoriaCatalogoResponse;
import com.atelier.backend.api.dto.PaginaResponse;
import com.atelier.backend.api.dto.ProductoCatalogoRequest;
import com.atelier.backend.api.dto.ProductoCatalogoResponse;
import com.atelier.backend.servicio.CatalogoComercialServicio;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/catalogo")
public class CatalogoComercialController {

    private final CatalogoComercialServicio servicio;

    public CatalogoComercialController(CatalogoComercialServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/categorias")
    public List<CategoriaCatalogoResponse> categorias() { return servicio.categorias(); }

    @PostMapping("/categorias")
    public ResponseEntity<CategoriaCatalogoResponse> crearCategoria(
            @Valid @RequestBody CategoriaCatalogoRequest datos) {
        CategoriaCatalogoResponse creada = servicio.crearCategoria(datos);
        return ResponseEntity.created(URI.create("/api/v1/catalogo/categorias/" + creada.id())).body(creada);
    }

    @PutMapping("/categorias/{id}")
    public CategoriaCatalogoResponse actualizarCategoria(
            @PathVariable Long id, @Valid @RequestBody CategoriaCatalogoRequest datos) {
        return servicio.actualizarCategoria(id, datos);
    }

    @DeleteMapping("/categorias/{id}")
    public ResponseEntity<Void> eliminarCategoria(@PathVariable Long id) {
        servicio.eliminarCategoria(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/productos")
    public PaginaResponse<ProductoCatalogoResponse> productos(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String temporada,
            @RequestParam(required = false) String estilo,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamano) {
        return servicio.listar(q, categoria, tipo, temporada, estilo, pagina, tamano);
    }

    @GetMapping("/productos/slug/{slug}")
    public ProductoCatalogoResponse porSlug(@PathVariable String slug) { return servicio.porSlug(slug); }

    @GetMapping("/productos/{id}")
    public ProductoCatalogoResponse porId(@PathVariable Long id) { return servicio.porId(id); }

    @PostMapping("/productos")
    public ResponseEntity<ProductoCatalogoResponse> crearProducto(
            @Valid @RequestBody ProductoCatalogoRequest datos) {
        ProductoCatalogoResponse creado = servicio.crearProducto(datos);
        return ResponseEntity.created(URI.create("/api/v1/catalogo/productos/" + creado.id())).body(creado);
    }

    @PutMapping("/productos/{id}")
    public ProductoCatalogoResponse actualizarProducto(
            @PathVariable Long id, @Valid @RequestBody ProductoCatalogoRequest datos) {
        return servicio.actualizarProducto(id, datos);
    }

    @DeleteMapping("/productos/{id}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        servicio.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }
}
