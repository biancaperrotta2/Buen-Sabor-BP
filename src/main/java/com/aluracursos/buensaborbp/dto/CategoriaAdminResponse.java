package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;

import java.util.List;

public record CategoriaAdminResponse(
        Long id,
        String denominacion,
        TipoCategoria tipo,
        Boolean publico,
        String imagenUrl,
        long cantidadArticulos,
        List<Subcategoria> subcategorias
) {
    public record Subcategoria(Long id, String denominacion, long cantidadArticulos) {}
}
