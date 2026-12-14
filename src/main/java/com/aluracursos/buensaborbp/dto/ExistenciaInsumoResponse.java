package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExistenciaInsumoResponse(
        Long id,
        LocalDate fechaCompra,
        Double cantidad,
        BigDecimal costoUnitario,
        BigDecimal costoTotal,
        LocalDate fechaVencimiento,
        boolean vencida
) {}
