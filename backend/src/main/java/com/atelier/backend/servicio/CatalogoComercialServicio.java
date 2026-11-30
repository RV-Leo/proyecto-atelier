package com.atelier.backend.servicio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelier.backend.api.dto.CategoriaCatalogoRequest;
import com.atelier.backend.api.dto.CategoriaCatalogoResponse;
import com.atelier.backend.api.dto.PaginaResponse;
import com.atelier.backend.api.dto.ProductoCatalogoRequest;
import com.atelier.backend.api.dto.ProductoCatalogoResponse;
import com.atelier.backend.dominio.CategoriaCatalogo;
import com.atelier.backend.dominio.ProductoCatalogo;
import com.atelier.backend.dominio.Slug;
import com.atelier.backend.repositorio.CategoriaCatalogoRepository;
import com.atelier.backend.repositorio.ProductoCatalogoRepository;

import jakarta.persistence.EntityNotFoundException;

@Service
@Transactional
public class CatalogoComercialServicio {

    private final CategoriaCatalogoRepository categorias;
    private final ProductoCatalogoRepository productos;

    public CatalogoComercialServicio(
            CategoriaCatalogoRepository categorias, ProductoCatalogoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaCatalogoResponse> categorias() {
        return categorias.findAll(Sort.by("orden").and(Sort.by("nombre")))
                .stream().map(CategoriaCatalogoResponse::desde).toList();
    }

    public CategoriaCatalogoResponse crearCategoria(CategoriaCatalogoRequest datos) {
        CategoriaCatalogo entidad = new CategoriaCatalogo();
        aplicar(datos, entidad);
        return CategoriaCatalogoResponse.desde(categorias.save(entidad));
    }

    public CategoriaCatalogoResponse actualizarCategoria(Long id, CategoriaCatalogoRequest datos) {
        CategoriaCatalogo entidad = categorias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe la categoría " + id));
        aplicar(datos, entidad);
        return CategoriaCatalogoResponse.desde(categorias.save(entidad));
    }

    public void eliminarCategoria(Long id) {
        categorias.delete(categorias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe la categoría " + id)));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ProductoCatalogoResponse> listar(
            String q, String categoria, String tipo, String temporada, String estilo,
            Integer pagina, Integer tamano) {
        Specification<ProductoCatalogo> filtro = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> condiciones = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), patron),
                        cb.like(cb.lower(root.get("descripcion")), patron),
                        cb.like(cb.lower(root.get("color")), patron),
                        cb.like(cb.lower(root.get("composicion")), patron)));
            }
            if (categoria != null && !categoria.isBlank()) {
                condiciones.add(cb.equal(root.get("categoria").get("slug"), categoria));
            }
            if (tipo != null && !tipo.isBlank()) {
                condiciones.add(cb.equal(cb.upper(root.get("tipo")), tipo.toUpperCase(Locale.ROOT)));
            }
            if (temporada != null && !temporada.isBlank()) {
                condiciones.add(cb.equal(cb.upper(root.get("temporada")), temporada.toUpperCase(Locale.ROOT)));
            }
            if (estilo != null && !estilo.isBlank()) {
                condiciones.add(cb.equal(cb.lower(root.get("estilo")), estilo.toLowerCase(Locale.ROOT)));
            }
            return cb.and(condiciones.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Sort orden = Sort.by(Sort.Direction.DESC, "creadoEn");
        if (pagina == null) {
            return PaginaResponse.completa(productos.findAll(filtro, orden)
                    .stream().map(ProductoCatalogoResponse::desde).toList());
        }
        return PaginaResponse.desde(productos.findAll(
                filtro, PaginaResponse.aPageable(pagina, tamano, orden))
                .map(ProductoCatalogoResponse::desde));
    }

    @Transactional(readOnly = true)
    public ProductoCatalogoResponse porSlug(String slug) {
        return ProductoCatalogoResponse.desde(productos.findBySlug(slug)
                .orElseThrow(() -> new EntityNotFoundException("No existe el producto " + slug)));
    }

    @Transactional(readOnly = true)
    public ProductoCatalogoResponse porId(Long id) {
        return ProductoCatalogoResponse.desde(productos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe el producto " + id)));
    }

    public ProductoCatalogoResponse crearProducto(ProductoCatalogoRequest datos) {
        ProductoCatalogo entidad = new ProductoCatalogo();
        aplicar(datos, entidad, null);
        return ProductoCatalogoResponse.desde(productos.save(entidad));
    }

    public ProductoCatalogoResponse actualizarProducto(Long id, ProductoCatalogoRequest datos) {
        ProductoCatalogo entidad = productos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe el producto " + id));
        aplicar(datos, entidad, id);
        return ProductoCatalogoResponse.desde(productos.save(entidad));
    }

    public void eliminarProducto(Long id) {
        productos.delete(productos.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe el producto " + id)));
    }

    private void aplicar(CategoriaCatalogoRequest datos, CategoriaCatalogo entidad) {
        entidad.setNombre(datos.nombre().trim());
        entidad.setSlug(slugCategoriaDisponible(datos.slug(), datos.nombre(), entidad.getId()));
        entidad.setDescripcion(datos.descripcion());
        entidad.setOrden(datos.orden());
    }

    private void aplicar(ProductoCatalogoRequest datos, ProductoCatalogo entidad, Long id) {
        String tipo = datos.tipo().toUpperCase(Locale.ROOT);
        if (!List.of("PRENDA", "TELA", "ACCESORIO").contains(tipo)) {
            throw new IllegalArgumentException("El tipo debe ser PRENDA, TELA o ACCESORIO.");
        }
        String temporada = datos.temporada().toUpperCase(Locale.ROOT);
        if (!List.of("PV", "OI", "AT").contains(temporada)) {
            throw new IllegalArgumentException("La temporada debe ser PV, OI o AT.");
        }
        CategoriaCatalogo categoria = categorias.findById(datos.categoriaId())
                .orElseThrow(() -> new EntityNotFoundException("No existe la categoría " + datos.categoriaId()));
        entidad.setNombre(datos.nombre().trim());
        entidad.setSlug(slugProductoDisponible(datos.slug(), datos.nombre(), id));
        entidad.setDescripcion(datos.descripcion());
        entidad.setTipo(tipo);
        entidad.setCategoria(categoria);
        entidad.setEstilo(datos.estilo());
        entidad.setTemporada(temporada);
        entidad.setColor(datos.color());
        entidad.setComposicion(datos.composicion());
        entidad.setPrecio(datos.precio());
        entidad.setUnidades(datos.unidades());
        entidad.setImagen(datos.imagen());
        entidad.setDestacado(Boolean.TRUE.equals(datos.esDestacado()));
        entidad.setTendencia(Boolean.TRUE.equals(datos.esTendencia()));
        entidad.setNuevo(Boolean.TRUE.equals(datos.esNuevo()));
    }

    private String slugCategoriaDisponible(String indicado, String nombre, Long idActual) {
        String base = Slug.de(indicado == null || indicado.isBlank() ? nombre : indicado);
        if (base.isBlank()) {
            throw new IllegalArgumentException("El nombre debe producir un slug válido.");
        }
        String candidato = base;
        int sufijo = 1;
        while (categorias.findBySlug(candidato)
                .map(categoria -> !categoria.getId().equals(idActual))
                .orElse(false)) {
            candidato = base + "-" + sufijo++;
        }
        return candidato;
    }

    private String slugProductoDisponible(String indicado, String nombre, Long idActual) {
        String base = Slug.de(indicado == null || indicado.isBlank() ? nombre : indicado);
        if (base.isBlank()) {
            throw new IllegalArgumentException("El nombre debe producir un slug válido.");
        }
        String candidato = base;
        int sufijo = 1;
        while (productos.findBySlug(candidato)
                .map(producto -> !producto.getId().equals(idActual))
                .orElse(false)) {
            candidato = base + "-" + sufijo++;
        }
        return candidato;
    }
}
