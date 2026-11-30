package com.atelier.backend.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.atelier.backend.dominio.Region;
import com.atelier.backend.dominio.Tendencia;

public interface TendenciaRepository extends JpaRepository<Tendencia, Long> {

    Optional<Tendencia> findBySlug(String slug);

    List<Tendencia> findByRegionOrderByCapturadoEnDesc(Region region);

    Page<Tendencia> findByRegion(Region region, Pageable pageable);
}
