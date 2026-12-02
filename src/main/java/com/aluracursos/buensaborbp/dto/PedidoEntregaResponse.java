package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

// Vista para el repartidor (página Entregas, historia #2): a dónde ir, a quién llamar, cuánto
// cobrar si es en efectivo y qué lleva (diálogo "Ver detalle").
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
    // Punto de entrega marcado en el mapa (null en pedidos anteriores a las coordenadas).
    Double latitud,
    Double longitud,
    List<ItemCocinaResponse> items
) {}
