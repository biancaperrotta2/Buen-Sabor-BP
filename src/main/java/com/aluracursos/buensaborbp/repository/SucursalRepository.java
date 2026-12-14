package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.Sucursal;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SucursalRepository extends BaseRepository<Sucursal, Long> {
    
    List<Sucursal> findByActivoTrue();

    List<Sucursal> findByEmpresaId(Long empresaId);
}
