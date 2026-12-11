package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.VentasDiaResponse;
import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;
import com.aluracursos.buensaborbp.entity.HistorialEstadoPedido;
import com.aluracursos.buensaborbp.entity.Pedido;
import com.aluracursos.buensaborbp.mapper.ArticuloInsumoMapper;
import com.aluracursos.buensaborbp.repository.ArticuloInsumoRepository;
import com.aluracursos.buensaborbp.repository.ArticuloManufacturadoRepository;
import com.aluracursos.buensaborbp.repository.PedidoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

// "Ventas del día": vendido = entregado; en curso y cancelados aparte.
@ExtendWith(MockitoExtension.class)
class VentasDiaTest {

    @Mock private PedidoRepository pedidoRepository;
    @Mock private ArticuloInsumoRepository insumoRepository;
    @Mock private ArticuloManufacturadoRepository manufacturadoRepository;
    @Mock private ArticuloInsumoMapper insumoMapper;

    private final LocalDate dia = LocalDate.of(2026, 12, 4);

    private Pedido pedido(long id, Estado estado, FormaPago forma, TipoEnvio envio, long total, long costo) {
        Pedido p = new Pedido();
        p.setId(id);
        p.setEstado(estado);
        p.setEstadoPago(EstadoPago.PAGADO);
        p.setFormaPago(forma);
        p.setTipoEnvio(envio);
        p.setFechaPedido(dia);
        p.setTotal(BigDecimal.valueOf(total));
        p.setCostoTotal(BigDecimal.valueOf(costo));
        p.setHistorial(new java.util.ArrayList<>(List.of(
                HistorialEstadoPedido.builder().estado(Estado.PENDIENTE).fecha(dia.atTime(19, 17, 5)).build())));
        p.setDetallePedidos(new java.util.ArrayList<>());
        return p;
    }

    @Test
    @DisplayName("Suma solo los entregados, calcula ticket y ganancia, y desglosa por forma de pago")
    void ventasDia_resumen() {
        when(pedidoRepository.findByFechaPedidoOrderByIdAsc(dia)).thenReturn(List.of(
                pedido(1, Estado.ENTREGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY, 12000, 5000),
                pedido(2, Estado.ENTREGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY, 4000, 1000),
                pedido(3, Estado.EN_PROCESO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY, 9000, 3000),
                pedido(4, Estado.CANCELADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY, 7000, 2000)));
        ReporteServiceImpl service = new ReporteServiceImpl(pedidoRepository, insumoRepository, manufacturadoRepository, insumoMapper);

        VentasDiaResponse r = service.ventasDia(dia);

        assertThat(r.cantidadVentas()).isEqualTo(2);
        assertThat(r.totalVendido()).isEqualByComparingTo("16000");
        assertThat(r.ticketPromedio()).isEqualByComparingTo("8000");
        assertThat(r.ganancia()).isEqualByComparingTo("10000");
        assertThat(r.cantidadEnCurso()).isEqualTo(1);
        assertThat(r.totalEnCurso()).isEqualByComparingTo("9000");
        assertThat(r.cantidadCanceladas()).isEqualTo(1);
        assertThat(r.porFormaPago()).extracting(VentasDiaResponse.Desglose::clave).containsExactly("EFECTIVO", "MERCADO_PAGO");
        assertThat(r.ordenes()).hasSize(4);
        assertThat(r.ordenes().get(0).hora()).isEqualTo(LocalTime.of(19, 17, 5));
    }

    @Test
    @DisplayName("Resumen de ingresos del panel: total vendido, costo y ganancia real de los entregados")
    void resumenIngresos_calculaGanancia() {
        when(pedidoRepository.findByFechaPedidoBetweenAndEstado(dia, dia, Estado.ENTREGADO)).thenReturn(List.of(
                pedido(1, Estado.ENTREGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY, 12000, 5000),
                pedido(2, Estado.ENTREGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY, 4000, 1000)));
        ReporteServiceImpl service = new ReporteServiceImpl(pedidoRepository, insumoRepository, manufacturadoRepository, insumoMapper);

        var r = service.resumenIngresos(dia, dia);

        assertThat(r.cantidadOrdenes()).isEqualTo(2);
        assertThat(r.totalIngresos()).isEqualByComparingTo("16000");
        assertThat(r.costoTotal()).isEqualByComparingTo("6000");
        assertThat(r.ganancia()).isEqualByComparingTo("10000");
    }
}
