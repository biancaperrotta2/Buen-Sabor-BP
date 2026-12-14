package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;

import java.util.List;

public record CategoriaFullResponse(
    Long id,
    String nombre,
    CategoriaBaseResponse categoriaPadre,
    List<CategoriaBaseResponse> subcategorias,
    TipoCategoria tipo,
    Boolean publico,
    String imagenUrl
) {}
