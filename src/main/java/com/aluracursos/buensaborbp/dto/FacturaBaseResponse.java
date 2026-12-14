package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;

import java.math.BigDecimal;
import java.time.LocalDate;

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
