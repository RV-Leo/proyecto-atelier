package com.atelier.backend.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelier.backend.dominio.PropuestaDiseno;

public interface PropuestaDisenoRepository extends JpaRepository<PropuestaDiseno, Long> {

    List<PropuestaDiseno> findByPrendaId(Long prendaId);

    /** Última imagen generada para una prenda, que es la que muestra la web. */
    Optional<PropuestaDiseno> findFirstByPrendaIdOrderByCreadoEnDesc(Long prendaId);
}
