package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;

import java.util.List;

// Fila de la tabla Categorías (historia #29) y su diálogo de detalle: la categoría principal con
// sus subcategorías activas (chips) y cuántos artículos tiene cada una.
public record CategoriaAdminResponse(
        Long id,
        String denominacion,
        TipoCategoria tipo,
        Boolean publico,
        String imagenUrl,
        // Artículos de la categoría y de todas sus subcategorías.
        long cantidadArticulos,
        List<Subcategoria> subcategorias
) {
    public record Subcategoria(Long id, String denominacion, long cantidadArticulos) {}
}
