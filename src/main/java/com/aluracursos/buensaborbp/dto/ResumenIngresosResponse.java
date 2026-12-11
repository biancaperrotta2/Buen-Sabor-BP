package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

/**
 * Resumen del gráfico "Ingresos" del panel de administración, sobre las órdenes ENTREGADAS del período:
 * cuántas son, cuánto se vendió, cuánto costaron los productos vendidos y la ganancia (venta − costo).
 */
public record ResumenIngresosResponse(
    long cantidadOrdenes,
    BigDecimal totalIngresos,
    BigDecimal costoTotal,
    BigDecimal ganancia
) {}
