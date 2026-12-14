package com.aluracursos.buensaborbp.dto;

import java.util.List;

public record ItemCocinaResponse(
    String nombre,
    Integer cantidad,
    String imagenUrl,
    String preparacion,
    List<ItemCocinaResponse> incluye
) {}
