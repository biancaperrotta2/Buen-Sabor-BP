package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record PedidoTablaResponse(
    Long id,
    LocalDate fechaPedido,
    LocalTime horaEstimadaFinalizacion,
    String cliente,
    TipoEnvio tipoEnvio,
    Estado estado,
    EstadoPago estadoPago,
    FormaPago formaPago,
    BigDecimal total,
    List<String> productos,
    String aclaraciones,
    List<Estado> estadosPermitidos
) {}
