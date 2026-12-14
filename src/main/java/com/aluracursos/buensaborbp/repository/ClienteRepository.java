package com.aluracursos.buensaborbp.repository;

import com.aluracursos.buensaborbp.entity.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface ClienteRepository extends BaseRepository<Cliente, Long> {

    @Query("SELECT c FROM Cliente c WHERE :busqueda = '' " +
            "OR LOWER(c.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :busqueda, '%')) " +
            "OR LOWER(c.email) LIKE LOWER(CONCAT('%', :busqueda, '%'))")
    Page<Cliente> buscar(@Param("busqueda") String busqueda, Pageable pageable);

    Optional<Cliente> findByEmail(String email);

    Optional<Cliente> findByUsuario(String usuario);

    List<Cliente> findByApellidoContainingIgnoreCase(String apellido);
}
