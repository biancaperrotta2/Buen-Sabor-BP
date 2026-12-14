package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;
import java.util.List;

public record ArticuloManufacturadoFullResponse(
        Long id,
        String denominacion,
        String descripcion,
        Integer tiempoEstimado,
        Boolean esSemielaborado,
        Double stockActual,
        Double stockMinimo,
        Double stockMaximo,
        BigDecimal precioVenta,
        BigDecimal precioCosto,
        BigDecimal ganancia,
        String preparacion,
        CategoriaFullResponse categoria,
        List<ImagenArticuloResponse> imagenes,
        List<ArticuloManufacturadoDetalleResponse> detalles,
        String unidadMedida,
        String unidadAbreviatura,
        Boolean activo,
        Boolean disponible,
        java.time.LocalDateTime fechaModificacion,
        NivelStock nivelStock
) {
}

