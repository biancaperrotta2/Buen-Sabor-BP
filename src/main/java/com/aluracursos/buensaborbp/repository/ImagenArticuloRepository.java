package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.ImagenArticulo;
import java.util.List;
import org.springframework.stereotype.Repository;


@Repository
public interface ImagenArticuloRepository extends BaseRepository<ImagenArticulo, Long> {

    List<ImagenArticulo> findByArticuloId(Long articuloId);

    void deleteByArticuloId(Long articuloId);
}
