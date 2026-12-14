package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.ExistenciaInsumo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExistenciaInsumoRepository extends JpaRepository<ExistenciaInsumo, Long> {

    List<ExistenciaInsumo> findByInsumo_IdOrderByFechaCompraDescIdDesc(Long insumoId);

    Optional<ExistenciaInsumo> findFirstByInsumo_IdOrderByFechaCompraDescIdDesc(Long insumoId);
}
