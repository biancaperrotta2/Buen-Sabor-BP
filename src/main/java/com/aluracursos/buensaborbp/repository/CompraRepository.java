package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.Compra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompraRepository extends JpaRepository<Compra, Long> {
    List<Compra> findAllByOrderByFechaDescIdDesc();
}
