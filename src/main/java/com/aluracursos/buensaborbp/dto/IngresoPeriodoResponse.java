package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

public record IngresoPeriodoResponse(
    String periodo,
    BigDecimal total
) {}
