package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

public record ArticuloInsumoBaseResponse(
    Long id,
    String denominacion,
    BigDecimal precioCompra,
    BigDecimal precioVenta,
    Float margen,
    Double stockActual,
    Double stockMinimo,
    Double stockMaximo,
    Boolean esParaElaborar,
    CategoriaBaseResponse categoria,
    Boolean activo,
    UnidadMedidaResponse unidadMedida,
    String imagenUrl,
    // Columna "Disponibilidad" de la tabla de Insumos (semáforo de NivelStock).
    NivelStock nivelStock
) {}
