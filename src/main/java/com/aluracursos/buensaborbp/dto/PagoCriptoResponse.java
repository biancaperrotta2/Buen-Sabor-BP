package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

public record PagoCriptoResponse(
    Long idPedido,
    String urlPago,
    BigDecimal montoUsd,
    BigDecimal cotizacionUsd
) {}
