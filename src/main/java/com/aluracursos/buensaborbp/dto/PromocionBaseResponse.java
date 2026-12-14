package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

public record PromocionBaseResponse(
    Long id,
    String nombre,
    BigDecimal precioVenta,
    String descripcionDescuento,
    String urlImagen,
    Boolean activo,
    Boolean disponible
) {}
