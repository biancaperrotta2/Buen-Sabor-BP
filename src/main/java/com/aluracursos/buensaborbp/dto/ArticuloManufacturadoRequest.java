package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.UnidadMedidaEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;

public record ArticuloManufacturadoRequest(
    @NotBlank(message = "La denominación es obligatoria")
    String denominacion,

    Boolean esSemielaborado,

    UnidadMedidaEnum unidadMedida,

    @PositiveOrZero(message = "El stock actual no puede ser negativo")
    Double stockActual,

    @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
    Double stockMinimo,

    @PositiveOrZero(message = "El stock máximo no puede ser negativo")
    Double stockMaximo,

    @NotBlank(message = "La descripción es obligatoria")
    String descripcion,

    BigDecimal precioVenta,

    Integer tiempoEstimado,

    String preparacion,

    CategoriaRequest categoria,
    List<ImagenArticuloRequest> imagenes,
    List<ArticuloManufacturadoDetalleRequest> articuloManufacturadoDetalles
) { }
