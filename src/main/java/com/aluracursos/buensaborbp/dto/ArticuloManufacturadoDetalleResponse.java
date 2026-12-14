package com.aluracursos.buensaborbp.dto;

public record ArticuloManufacturadoDetalleResponse(
    Double cantidad,
    Long idComponente,
    String nombreComponente,
    Boolean esSemielaborado,
    String unidadComponente,
    java.math.BigDecimal costoUnitarioComponente
) {}
