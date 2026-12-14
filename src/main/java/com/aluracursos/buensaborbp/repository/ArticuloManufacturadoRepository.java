package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.ArticuloManufacturado;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArticuloManufacturadoRepository extends JpaRepository <ArticuloManufacturado, Long> {

    Page<ArticuloManufacturado> findAllByActivoTrueAndEsSemielaboradoFalse(PageRequest of);

    Page<ArticuloManufacturado> findAllByEsSemielaboradoFalse(PageRequest of);

    List<ArticuloManufacturado> findByActivoTrueAndEsSemielaboradoFalseOrderByNombreAsc();

    Page<ArticuloManufacturado> findAllByEsSemielaboradoTrue(PageRequest of);

    List<ArticuloManufacturado> findByActivoTrueAndEsSemielaboradoTrue();

    @Query("SELECT m FROM ArticuloManufacturado m WHERE m.esSemielaborado = false " +
            "AND (:busqueda = '' OR LOWER(m.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%')))")
    Page<ArticuloManufacturado> buscarProductos(@Param("busqueda") String busqueda, Pageable pageable);

    @Query("SELECT m FROM ArticuloManufacturado m WHERE m.esSemielaborado = true " +
            "AND (:busqueda = '' OR LOWER(m.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%')))")
    Page<ArticuloManufacturado> buscarSemielaborados(@Param("busqueda") String busqueda, Pageable pageable);
}
