package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

public record SemielaboradoAdminResponse(
        Long id,
        String denominacion,
        String imagenUrl,
        BigDecimal precioCosto,
        Double stockActual,
        Double stockMinimo,
        Double stockMaximo,
        String unidadAbreviatura,
        NivelStock nivelStock,
        Boolean activo,
        CategoriaBaseResponse categoria
) {}
