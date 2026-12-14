package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExistenciaSemielaboradoResponse(
        Long id,
        LocalDate fechaElaboracion,
        LocalDate fechaVencimiento,
        Double cantidad,
        Double cantidadRestante,
        BigDecimal costoUnitario,
        BigDecimal costoTotal,
        String estado,
        boolean editable
) {}
