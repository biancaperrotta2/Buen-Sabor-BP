package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.ArticuloManufacturadoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArticuloManufacturadoDetalleRepository extends JpaRepository<ArticuloManufacturadoDetalle, Long> {

    List<ArticuloManufacturadoDetalle> findByComponente_Id(Long componenteId);
}
