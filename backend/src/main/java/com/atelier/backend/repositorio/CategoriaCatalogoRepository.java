package com.atelier.backend.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelier.backend.dominio.CategoriaCatalogo;

public interface CategoriaCatalogoRepository extends JpaRepository<CategoriaCatalogo, Long> {
    Optional<CategoriaCatalogo> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
