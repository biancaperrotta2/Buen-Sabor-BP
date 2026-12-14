package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public record PedidoEntregaResponse(
    Long id,
    Estado estadoPedido,
    String domicilioSnapshot,
    String aclaracionDomicilio,
    BigDecimal total,
    FormaPago formaPago,
    EstadoPago estadoPago,
    LocalTime horaEstimadaFinalizacion,
    String nombreCliente,
    String telefonoCliente,
    Double latitud,
    Double longitud,
    List<ItemCocinaResponse> items
) {}
