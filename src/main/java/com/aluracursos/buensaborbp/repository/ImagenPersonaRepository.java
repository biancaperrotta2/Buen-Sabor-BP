package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.ImagenUsuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ImagenPersonaRepository extends BaseRepository<ImagenUsuario, Long> {
    @Query("SELECT i FROM ImagenUsuario i WHERE i.usuario.id_usuario = :usuarioId")
    Optional<ImagenUsuario> findByPersonaId(@Param("usuarioId") Long usuarioId);
}