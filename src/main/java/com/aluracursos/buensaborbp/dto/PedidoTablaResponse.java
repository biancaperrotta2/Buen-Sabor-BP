package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Fila de las tablas de Órdenes (cajero) y Cocina (figuras 32 y 36): Orden, Cliente, Tiempo,
// Envío y Estado, más lo que necesita Órdenes para avisar pagos pendientes.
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
    // Para las tarjetas del tablero: "2 × Combo Clásico", aclaraciones del cliente y los estados a
    // los que el usuario logueado puede pasar el pedido (mismo cálculo que el diálogo).
    List<String> productos,
    String aclaraciones,
    List<Estado> estadosPermitidos
) {}
