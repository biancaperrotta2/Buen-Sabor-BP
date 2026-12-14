package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

public record InsumoMenuResponse(
        Long id,
        String denominacion,
        BigDecimal precioVenta,
        String imagenUrl,
        CategoriaBaseResponse categoria,
        Boolean disponible
) {}
