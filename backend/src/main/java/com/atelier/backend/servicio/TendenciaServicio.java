package com.atelier.backend.servicio;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityNotFoundException;

import com.atelier.backend.api.dto.PaginaResponse;
import com.atelier.backend.api.dto.TendenciaRequest;
import com.atelier.backend.api.dto.TendenciaResponse;
import com.atelier.backend.dominio.Tendencia;
import com.atelier.backend.repositorio.TendenciaRepository;

/**
 * Tendencias capturadas de Pinterest y tiendas de marca.
 *
 * <p>El campo {@code url_origen} es único a propósito: cada tendencia se guarda
 * una sola vez aunque dos rastreos distintas la encuentren.
 */
@Service
@Transactional
public class TendenciaServicio {

    private final TendenciaRepository tendencias;

    public TendenciaServicio(TendenciaRepository tendencias) {
        this.tendencias = tendencias;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<TendenciaResponse> listar(Integer pagina, Integer tamano) {
        if (pagina == null) {
            return PaginaResponse.completa(
                    tendencias.findAll(Sort.by("capturadoEn").descending())
                            .stream()
                            .map(TendenciaResponse::desde)
                            .toList());
        }
        return PaginaResponse.desde(tendencias
                .findAll(PaginaResponse.aPageable(pagina, tamano, Sort.by("capturadoEn").descending()))
                .map(TendenciaResponse::desde));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<TendenciaResponse> porRegion(
            com.atelier.backend.dominio.Region region, Integer pagina, Integer tamano) {
        if (pagina == null) {
            return PaginaResponse.completa(
                    tendencias.findByRegionOrderByCapturadoEnDesc(region)
                            .stream()
                            .map(TendenciaResponse::desde)
                            .toList());
        }
        return PaginaResponse.desde(tendencias
                .findByRegion(region, PaginaResponse.aPageable(
                        pagina, tamano, Sort.by("capturadoEn").descending()))
                .map(TendenciaResponse::desde));
    }

    public TendenciaResponse crear(TendenciaRequest datos) {
        Tendencia tendencia = new Tendencia();
        aplicar(datos, tendencia);

        try {
            return TendenciaResponse.desde(tendencias.save(tendencia));
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("La tendencia de esa URL ya fue registrada", e);
        }
    }

    public TendenciaResponse actualizar(Long id, TendenciaRequest datos) {
        Tendencia tendencia = tendencias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe la tendencia " + id));
        aplicar(datos, tendencia);
        return TendenciaResponse.desde(tendencias.save(tendencia));
    }

    public void eliminar(Long id) {
        tendencias.delete(tendencias.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No existe la tendencia " + id)));
    }

    private void aplicar(TendenciaRequest datos, Tendencia tendencia) {
        tendencia.setTitulo(datos.titulo());
        tendencia.setRegion(datos.region());
        tendencia.setFuente(datos.fuente());
        tendencia.setUrlOrigen(datos.urlOrigen());
        tendencia.setImagenUrl(datos.imagenUrl());
        tendencia.setColores(datos.colores());
        tendencia.setEstilo(datos.estilo());
        tendencia.setTela(datos.tela());
        tendencia.setSlug(slug(datos.slug(), datos.titulo(), tendencia.getId()));
        tendencia.setTipo(datos.tipo() == null || datos.tipo().isBlank() ? "ESTILO" : datos.tipo());
        tendencia.setTemporada(datos.temporada() == null ? "" : datos.temporada());
        tendencia.setColor(datos.color() == null ? "" : datos.color());
        tendencia.setPopularidad(datos.popularidad() == null ? 0 : Math.max(0, Math.min(100, datos.popularidad())));
        tendencia.setActiva(datos.activa() == null || datos.activa());
        tendencia.setOrden(datos.orden() == null ? 0 : Math.max(0, datos.orden()));

    }

    private String slug(String indicado, String titulo, Long idActual) {
        String fuente = indicado == null || indicado.isBlank() ? titulo : indicado;
        String base = java.text.Normalizer.normalize(fuente.toLowerCase(java.util.Locale.ROOT),
                java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        base = base.substring(0, Math.min(120, base.length()));
        String candidato = base;
        int sufijo = 1;
        while (tendencias.findBySlug(candidato)
                .map(existente -> !existente.getId().equals(idActual)).orElse(false)) {
            String terminacion = "-" + sufijo++;
            candidato = base.substring(0, Math.min(base.length(), 120 - terminacion.length())) + terminacion;
        }
        return candidato;
    }
}
