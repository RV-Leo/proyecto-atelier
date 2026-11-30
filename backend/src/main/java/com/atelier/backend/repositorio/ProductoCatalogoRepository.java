package com.atelier.backend.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.atelier.backend.dominio.ProductoCatalogo;

public interface ProductoCatalogoRepository
        extends JpaRepository<ProductoCatalogo, Long>, JpaSpecificationExecutor<ProductoCatalogo> {
    Optional<ProductoCatalogo> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
