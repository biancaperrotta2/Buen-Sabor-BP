package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;

public record VerificacionPagoResponse(
        Long idPedido,
        EstadoPago estadoPago,
        boolean pagoEncontrado
) {}
