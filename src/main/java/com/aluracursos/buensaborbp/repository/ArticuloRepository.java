package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.Articulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface ArticuloRepository extends JpaRepository<Articulo, Long> {

    long countByCategoria_IdIn(Collection<Long> categoriaIds);
}
