package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;

import java.math.BigDecimal;
import java.time.LocalDate;

// Una fila de la tabla de Facturas del admin. formaPago y estadoPago no se ven en la tabla, pero
// van al "Exportar a Excel" (historia #13).
public record FacturaBaseResponse(
    Long idFactura,
    Long idPedido,
    Long idCliente,
    String nombreCliente,
    LocalDate fecha,
    BigDecimal total,
    String numeroFactura,
    FormaPago formaPago,
    EstadoPago estadoPago
) {}
