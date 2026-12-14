package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.Categoria;
import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria,Long> {
    List<Categoria> findByCategoriaPadreIdAndActivoTrue(Long categoriaPadreId);
    Optional<Categoria> findByDenominacion (String denominacion);
    List<Categoria> findByCategoriaPadreIsNullAndActivoTrue();

    @Query("SELECT c FROM Categoria c WHERE c.categoriaPadre IS NULL AND c.activo = true " +
            "AND (:tipo IS NULL OR c.tipo = :tipo) " +
            "AND (:busqueda = '' OR LOWER(c.denominacion) LIKE LOWER(CONCAT('%', :busqueda, '%')))")
    Page<Categoria> buscarPrincipales(@Param("busqueda") String busqueda, @Param("tipo") TipoCategoria tipo, Pageable pageable);
}
