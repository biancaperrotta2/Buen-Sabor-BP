package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record VentasDiaResponse(
        LocalDate fecha,
        long cantidadVentas,
        BigDecimal totalVendido,
        BigDecimal ticketPromedio,
        BigDecimal costoVendido,
        BigDecimal ganancia,
        long cantidadEnCurso,
        BigDecimal totalEnCurso,
        long cantidadCanceladas,
        List<Desglose> porFormaPago,
        List<Desglose> porTipoEnvio,
        List<Orden> ordenes
) {
    public record Desglose(String clave, long cantidad, BigDecimal total) {}

    public record Orden(Long id, LocalTime hora, String cliente, int productos, FormaPago formaPago,
                        TipoEnvio tipoEnvio, Estado estado, EstadoPago estadoPago, BigDecimal total) {}
}
