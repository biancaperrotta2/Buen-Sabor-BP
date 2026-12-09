package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.entity.Empleado;
import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;
import com.aluracursos.buensaborbp.entity.Pedido;
import com.aluracursos.buensaborbp.mapper.PedidoMapper;
import com.aluracursos.buensaborbp.repository.CarritoRepository;
import com.aluracursos.buensaborbp.repository.ClienteRepository;
import com.aluracursos.buensaborbp.repository.DomicilioRepository;
import com.aluracursos.buensaborbp.repository.EmpleadoRepository;
import com.aluracursos.buensaborbp.repository.FacturaRepository;
import com.aluracursos.buensaborbp.repository.PedidoRepository;
import com.aluracursos.buensaborbp.repository.SucursalRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.time.OffsetDateTime;
import com.mercadopago.resources.payment.Payment;
import com.aluracursos.buensaborbp.dto.VerificacionPagoResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Cubre las reglas del "Pedido payment/invoice workflow" agregadas el 2026-09-21 (ver
// CLAUDE.md): bloquear aceptar un Mercado Pago no pagado, confirmar cobro en efectivo como
// paso separado, y facturar sola al quedar Entregado+Pagado sin importar el orden. Son
// unitarios con Mockito: sin Spring, sin base de datos, solo la clase con sus dependencias
// mockeadas.
@ExtendWith(MockitoExtension.class)
class PedidoServiceImplTest {

    @Mock private PedidoRepository pedidoRepository;
    @Mock private PedidoMapper pedidoMapper;
    @Mock private CarritoRepository carritoRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private DomicilioRepository domicilioRepository;
    @Mock private EmpleadoRepository empleadoRepository;
    @Mock private SucursalRepository sucursalRepository;
    @Mock private FacturaService facturaService;
    @Mock private FacturaRepository facturaRepository;
    @Mock private MercadoPagoPagos mercadoPagoPagos;
    @Mock private TiempoEstimadoPedido tiempoEstimadoPedido;
    @Mock private PasarelaCripto coinGatePagos;

    private PedidoServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PedidoServiceImpl(pedidoRepository, pedidoMapper, carritoRepository, clienteRepository,
                domicilioRepository, empleadoRepository, sucursalRepository, facturaService, facturaRepository,
                mercadoPagoPagos, tiempoEstimadoPedido, coinGatePagos);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "cotizacionUsd", new java.math.BigDecimal("1500"));
        org.springframework.test.util.ReflectionTestUtils.setField(service, "backUrlSuccess", "http://localhost:5173/pago/exito");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "backUrlFailure", "http://localhost:5173/pago/error");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "callbackCripto", "https://ejemplo.test/webhooks/coingate");
        // save() se llama al final de casi todos los métodos; devolver el mismo objeto que
        // recibe alcanza para que el resto de la aserción (estado del Pedido en memoria) valga.
        lenient().when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Pedido pedido(Long id, Estado estado, EstadoPago estadoPago, FormaPago formaPago, TipoEnvio tipoEnvio) {
        return Pedido.builder()
                .id(id).estado(estado).estadoPago(estadoPago).formaPago(formaPago).tipoEnvio(tipoEnvio)
                .detallePedidos(java.util.List.of())
                .build();
    }

    @Nested
    @DisplayName("cambiarEstado")
    class CambiarEstado {

        @Test
        @DisplayName("Una transición fuera de la máquina de estados se rechaza")
        void transicionInvalida_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> service.cambiarEstado(1L, Estado.PREPARADO));

            assertThat(ex.getMessage()).contains("PENDIENTE").contains("PREPARADO");
        }

        @Test
        @DisplayName("No se puede aceptar (PENDIENTE->EN_PROCESO) un Mercado Pago todavía no pagado")
        void aceptarMercadoPagoNoPagado_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.cambiarEstado(1L, Estado.EN_PROCESO));
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        @DisplayName("Si el Mercado Pago ya está pagado, sí se puede aceptar y confirma el stock")
        void aceptarMercadoPagoPagado_permite() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PAGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.cambiarEstado(1L, Estado.EN_PROCESO);

            assertThat(p.getEstado()).isEqualTo(Estado.EN_PROCESO);
        }

        @Test
        @DisplayName("Un pedido en efectivo se puede aceptar sin importar el estado de pago")
        void aceptarEfectivo_permiteSinImportarPago() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.cambiarEstado(1L, Estado.EN_PROCESO);

            assertThat(p.getEstado()).isEqualTo(Estado.EN_PROCESO);
        }

        @Test
        @DisplayName("Entregar un DELIVERY por el endpoint genérico se rechaza (es flujo del repartidor)")
        void entregarDeliveryPorEndpointGenerico_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> service.cambiarEstado(1L, Estado.ENTREGADO));
            assertThat(ex.getMessage()).contains("repartidor");
        }

        @Test
        @DisplayName("Cancelar un pedido libera el stock reservado")
        void cancelar_liberaStock() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            // liberarStock() sobre detallePedidos vacío no rompe nada; lo que importa acá es
            // que el estado termine en CANCELADO (el detalle de qué se libera ya está
            // cubierto por PedidoTest).
            service.cambiarEstado(1L, Estado.CANCELADO);

            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
        }

        @Test
        @DisplayName("Al entregar con el pago ya confirmado, factura sola")
        void entregarConPagoConfirmado_generaFactura() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(facturaRepository.existsByPedidoId(1L)).thenReturn(false);

            service.cambiarEstado(1L, Estado.ENTREGADO);

            verify(facturaService).generarFacturaDesdePedido(1L);
        }

        @Test
        @DisplayName("Al entregar SIN el pago confirmado, no factura (efectivo sin cobrar todavía)")
        void entregarSinPago_noFactura() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.cambiarEstado(1L, Estado.ENTREGADO);

            verify(facturaService, never()).generarFacturaDesdePedido(anyLong());
        }

        @Test
        @DisplayName("Si ya existe una factura para el pedido, no la genera de nuevo")
        void yaFacturado_noFacturaDeNuevo() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(facturaRepository.existsByPedidoId(1L)).thenReturn(true);

            service.cambiarEstado(1L, Estado.ENTREGADO);

            verify(facturaService, never()).generarFacturaDesdePedido(anyLong());
        }

        @Test
        @DisplayName("Pedido inexistente: EntityNotFoundException")
        void pedidoInexistente_lanzaExcepcion() {
            when(pedidoRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(EntityNotFoundException.class, () -> service.cambiarEstado(99L, Estado.EN_PROCESO));
        }
    }

    @Nested
    @DisplayName("confirmarCobroEfectivo")
    class ConfirmarCobroEfectivo {

        @Test
        @DisplayName("Un pedido de Mercado Pago se rechaza (su pago lo confirma el webhook, no este endpoint)")
        void pedidoMercadoPago_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> service.confirmarCobroEfectivo(1L));
            assertThat(ex.getMessage()).contains("Mercado Pago");
        }

        @Test
        @DisplayName("Un pedido ya cancelado se rechaza")
        void pedidoCancelado_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.CANCELADO, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.confirmarCobroEfectivo(1L));
        }

        @Test
        @DisplayName("Un pedido ya cobrado no se puede volver a cobrar")
        void yaCobrado_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.confirmarCobroEfectivo(1L));
        }

        @Test
        @DisplayName("Marca PAGADO; si el pedido ya estaba Entregado, factura en el mismo paso")
        void marcaPagado_facturaSiYaEntregado() {
            Pedido p = pedido(1L, Estado.ENTREGADO, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(facturaRepository.existsByPedidoId(1L)).thenReturn(false);

            service.confirmarCobroEfectivo(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            verify(facturaService).generarFacturaDesdePedido(1L);
        }

        @Test
        @DisplayName("Marca PAGADO sin facturar todavía si el pedido no fue entregado aún")
        void marcaPagado_sinFacturarSiNoEntregado() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.confirmarCobroEfectivo(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            verify(facturaService, never()).generarFacturaDesdePedido(anyLong());
        }
    }

    @Nested
    @DisplayName("tomarPedido (repartidor)")
    class TomarPedido {

        @Test
        @DisplayName("No se puede tomar un pedido que no es de delivery")
        void noEsDelivery_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.tomarPedido(1L, 5L));
        }

        @Test
        @DisplayName("No se puede tomar un pedido que todavía no está PREPARADO")
        void noEstaPreparado_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.EN_PROCESO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.tomarPedido(1L, 5L));
        }

        @Test
        @DisplayName("Un pedido ya tomado por otro repartidor no se puede volver a tomar")
        void yaTomado_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY);
            p.setRepartidor(Empleado.builder().build());
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.tomarPedido(1L, 5L));
        }

        @Test
        @DisplayName("Asigna el repartidor y pasa a EN_CAMINO")
        void tomaElPedido() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY);
            Empleado repartidor = Empleado.builder().build();
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(empleadoRepository.findById(5L)).thenReturn(Optional.of(repartidor));

            service.tomarPedido(1L, 5L);

            assertThat(p.getRepartidor()).isSameAs(repartidor);
            assertThat(p.getEstado()).isEqualTo(Estado.EN_CAMINO);
        }
    }

    @Nested
    @DisplayName("marcarEntregado (repartidor)")
    class MarcarEntregado {

        @Test
        @DisplayName("No se puede entregar un pedido que no está EN_CAMINO")
        void noEstaEnCamino_lanzaExcepcion() {
            Pedido p = pedido(1L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.marcarEntregado(1L));
        }

        @Test
        @DisplayName("Un delivery de Mercado Pago ya pagado factura solo al entregarse")
        void entregaConMercadoPagoPagado_facturaSola() {
            Pedido p = pedido(1L, Estado.EN_CAMINO, EstadoPago.PAGADO, FormaPago.MERCADO_PAGO, TipoEnvio.DELIVERY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(facturaRepository.existsByPedidoId(1L)).thenReturn(false);

            service.marcarEntregado(1L);

            assertThat(p.getEstado()).isEqualTo(Estado.ENTREGADO);
            verify(facturaService).generarFacturaDesdePedido(1L);
        }
    }

    // verificarPago: el sistema le pregunta a Mercado Pago en vez de esperar el webhook (que
    // depende de que MP pueda llegar al servidor). Usa la misma lógica que el webhook.
    @Nested
    @DisplayName("verificarPago")
    class VerificarPago {
        private Payment pago(String status, OffsetDateTime fecha) {
            Payment p = org.mockito.Mockito.mock(Payment.class);
            lenient().when(p.getStatus()).thenReturn(status);
            lenient().when(p.getDateCreated()).thenReturn(fecha);
            lenient().when(p.getId()).thenReturn(99L);
            return p;
        }

        @Test
        @DisplayName("Con un pago aprobado en MP, el pedido pasa a PAGADO")
        void aprobado_marcaPagado() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            Payment aprobado = pago("approved", OffsetDateTime.now());
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of(aprobado));

            VerificacionPagoResponse r = service.verificarPago(1L);

            assertThat(r.pagoEncontrado()).isTrue();
            assertThat(r.estadoPago()).isEqualTo(EstadoPago.PAGADO);
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
        }

        @Test
        @DisplayName("Con un pago rechazado, el pedido se cancela (misma regla que el webhook)")
        void rechazado_cancelaPedido() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            Payment rechazado = pago("rejected", OffsetDateTime.now());
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of(rechazado));

            service.verificarPago(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.RECHAZADO);
            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
        }

        @Test
        @DisplayName("Si hay un rechazado y uno aprobado, gana el aprobado")
        void rechazadoYAprobado_ganaAprobado() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            Payment rechazado = pago("rejected", OffsetDateTime.now());
            Payment aprobado = pago("approved", OffsetDateTime.now().minusMinutes(5));
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of(rechazado, aprobado));

            service.verificarPago(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
        }

        @Test
        @DisplayName("Sin pagos en MP, no cambia nada y avisa que no encontró pago")
        void sinPagos_noCambiaNada() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of());

            VerificacionPagoResponse r = service.verificarPago(1L);

            assertThat(r.pagoEncontrado()).isFalse();
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PENDIENTE);
            verify(pedidoRepository, never()).save(any());
        }

        @Test
        @DisplayName("Un intento rechazado posterior no deshace un pago ya aprobado (webhook)")
        void rechazadoDespuesDeAprobado_noCancela() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PAGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            com.aluracursos.buensaborbp.entity.DetalleMercadoPago d = new com.aluracursos.buensaborbp.entity.DetalleMercadoPago();
            d.setId_Pago(10L);
            p.setDetalleMercadoPago(d);
            Payment rechazado = pago("rejected", OffsetDateTime.now());
            lenient().when(rechazado.getId()).thenReturn(11L);
            when(rechazado.getExternalReference()).thenReturn("1");
            when(mercadoPagoPagos.obtener(11L)).thenReturn(rechazado);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.procesarNotificacionPago(11L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
        }

        @Test
        @DisplayName("Un pedido en efectivo no se verifica en Mercado Pago")
        void efectivo_rechaza() {
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(
                    pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY)));

            assertThrows(IllegalStateException.class, () -> service.verificarPago(1L));
            org.mockito.Mockito.verifyNoInteractions(mercadoPagoPagos);
        }
    }

    @Nested
    @DisplayName("rechazar (botón Rechazar de Caja)")
    class Rechazar {
        private Pedido pagadoConMercadoPago() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PAGADO, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            com.aluracursos.buensaborbp.entity.DetalleMercadoPago d = new com.aluracursos.buensaborbp.entity.DetalleMercadoPago();
            d.setId_Pago(99L);
            p.setDetalleMercadoPago(d);
            return p;
        }

        @Test
        @DisplayName("Cancela el pendiente y guarda el motivo para el cliente")
        void cancelaConMotivo() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.rechazar(1L, "  No tenemos rúcula  ", false);

            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
            assertThat(p.getMotivoCancelacion()).isEqualTo("No tenemos rúcula");
            org.mockito.Mockito.verifyNoInteractions(mercadoPagoPagos);
        }

        @Test
        @DisplayName("Al rechazarlo deja pendiente el aviso para el cliente, y se puede marcar como visto")
        void rechazo_dejaAvisoParaElCliente() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            assertThat(p.getAvisoCancelacionPendiente()).isFalse();

            service.rechazar(1L, "Sin stock de pan", false);
            assertThat(p.getAvisoCancelacionPendiente()).isTrue();

            service.marcarAvisoCancelacionVisto(1L);
            assertThat(p.getAvisoCancelacionPendiente()).isFalse();
        }

        @Test
        @DisplayName("Si ya estaba pagado con Mercado Pago, reintegra el pago")
        void pagadoConMercadoPago_reintegra() {
            Pedido p = pagadoConMercadoPago();
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.rechazar(1L, "Cerramos antes", false);

            verify(mercadoPagoPagos).reintegrar(99L);
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.REINTEGRADO);
            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
        }

        @Test
        @DisplayName("Si Mercado Pago no puede reintegrar, el pedido sigue pendiente")
        void reintegroFalla_noCancela() {
            Pedido p = pagadoConMercadoPago();
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            org.mockito.Mockito.doThrow(new IllegalStateException("MP caído")).when(mercadoPagoPagos).reintegrar(99L);

            assertThrows(IllegalStateException.class, () -> service.rechazar(1L, "Cerramos antes", false));
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            verify(pedidoRepository, never()).save(any(Pedido.class));
        }

        @Test
        @DisplayName("Sin motivo no se rechaza")
        void sinMotivo() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalArgumentException.class, () -> service.rechazar(1L, "   ", false));
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
        }

        @Test
        @DisplayName("Un pedido ya aceptado no se puede rechazar")
        void yaAceptado() {
            Pedido p = pedido(1L, Estado.EN_PROCESO, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.rechazar(1L, "Motivo", false));
        }

        @Test
        @DisplayName("El cambio de estado genérico no cancela un Mercado Pago ya cobrado")
        void cambiarEstado_noCancelaPagadoConMercadoPago() {
            Pedido p = pagadoConMercadoPago();
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.cambiarEstado(1L, Estado.CANCELADO));
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
        }

        @Test
        @DisplayName("Con reintegro manual se cancela sin llamar a Mercado Pago y queda para devolver")
        void reintegroManual_cancelaYQuedaPendiente() {
            Pedido p = pagadoConMercadoPago();
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.rechazar(1L, "Cerramos antes", true);

            org.mockito.Mockito.verifyNoInteractions(mercadoPagoPagos);
            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            assertThat(p.getReintegroPendiente()).isTrue();
        }

        @Test
        @DisplayName("Marcar como devuelto deja el pago reintegrado")
        void marcarReintegrado() {
            Pedido p = pagadoConMercadoPago();
            p.setEstado(Estado.CANCELADO);
            p.setReintegroPendiente(true);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.marcarReintegrado(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.REINTEGRADO);
            assertThat(p.getReintegroPendiente()).isFalse();
        }

        @Test
        @DisplayName("No se puede marcar como devuelto un pedido sin reintegro pendiente")
        void marcarReintegrado_sinPendiente() {
            Pedido p = pagadoConMercadoPago();
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(IllegalStateException.class, () -> service.marcarReintegrado(1L));
        }

        @Test
        @DisplayName("Con reintegro manual pendiente, verificar el pago no reintenta el reintegro")
        void reintegroPendiente_verificarNoReintenta() {
            Pedido p = pagadoConMercadoPago();
            p.setEstado(Estado.CANCELADO);
            p.setReintegroPendiente(true);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            Payment aprobado = org.mockito.Mockito.mock(Payment.class);
            when(aprobado.getStatus()).thenReturn("approved");
            when(aprobado.getId()).thenReturn(99L);
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of(aprobado));

            service.verificarPago(1L);

            verify(mercadoPagoPagos, never()).reintegrar(anyLong());
            assertThat(p.getReintegroPendiente()).isTrue();
        }

        @Test
        @DisplayName("Cuando MP avisa que se devolvió desde el panel, se cierra el reintegro pendiente")
        void reintegroPendiente_avisoRefunded() {
            Pedido p = pagadoConMercadoPago();
            p.setEstado(Estado.CANCELADO);
            p.setReintegroPendiente(true);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            Payment devuelto = org.mockito.Mockito.mock(Payment.class);
            when(devuelto.getStatus()).thenReturn("refunded");
            when(devuelto.getId()).thenReturn(99L);
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of(devuelto));

            service.verificarPago(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.REINTEGRADO);
            assertThat(p.getReintegroPendiente()).isFalse();
        }

        @Test
        @DisplayName("Si el cliente paga un pedido ya rechazado, se le devuelve la plata")
        void pagoTardioDeUnRechazado_reintegra() {
            Pedido p = pedido(1L, Estado.CANCELADO, EstadoPago.PENDIENTE, FormaPago.MERCADO_PAGO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            Payment aprobado = org.mockito.Mockito.mock(Payment.class);
            when(aprobado.getStatus()).thenReturn("approved");
            when(aprobado.getId()).thenReturn(99L);
            when(mercadoPagoPagos.buscarPorPedido(1L)).thenReturn(List.of(aprobado));

            service.verificarPago(1L);

            verify(mercadoPagoPagos).reintegrar(99L);
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.REINTEGRADO);
        }
    }

    @Nested
    @DisplayName("Pago con criptomonedas (CoinGate)")
    class PagoCripto {
        private Pedido pedidoCripto(Estado estado, EstadoPago estadoPago) {
            Pedido p = pedido(1L, estado, estadoPago, FormaPago.CRIPTO, TipoEnvio.TAKE_AWAY);
            p.setTotal(new java.math.BigDecimal("13500"));
            p.setDetallePedidos(new java.util.ArrayList<>());
            return p;
        }

        private PasarelaCripto.OrdenCripto orden(String status) {
            return new PasarelaCripto.OrdenCripto(77L, status, "1", "https://pay-sandbox.coingate.com/invoice/abc");
        }

        @Test
        @DisplayName("Crea la orden en dólares con la cotización fija y guarda el token")
        @SuppressWarnings("unchecked")
        void crearPago_convierteADolares() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(coinGatePagos.crearOrden(any())).thenReturn(orden("new"));

            var r = service.crearPagoCripto(1L);

            org.mockito.ArgumentCaptor<java.util.Map<String, String>> campos = org.mockito.ArgumentCaptor.forClass(java.util.Map.class);
            verify(coinGatePagos).crearOrden(campos.capture());
            assertThat(campos.getValue()).containsEntry("price_amount", "9.00").containsEntry("price_currency", "USD")
                    .containsEntry("order_id", "1").containsEntry("success_url", "http://localhost:5173/pago/exito?external_reference=1");
            assertThat(campos.getValue().get("token")).isEqualTo(p.getTokenPagoCripto()).isNotBlank();
            assertThat(r.montoUsd()).isEqualByComparingTo("9.00");
            assertThat(p.getIdOrdenCripto()).isEqualTo(77L);
            assertThat(p.getUrlPagoCripto()).isEqualTo(r.urlPago());
        }

        @Test
        @DisplayName("Si ya hay una orden abierta, la reutiliza en vez de crear otra")
        void crearPago_reutilizaOrdenAbierta() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            p.setIdOrdenCripto(77L);
            p.setUrlPagoCripto("https://pay-sandbox.coingate.com/invoice/abc");
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(coinGatePagos.obtenerOrden(77L)).thenReturn(orden("pending"));

            var r = service.crearPagoCripto(1L);

            assertThat(r.urlPago()).isEqualTo("https://pay-sandbox.coingate.com/invoice/abc");
            verify(coinGatePagos, never()).crearOrden(any());
        }

        @Test
        @DisplayName("Un aviso con token inválido no toca el pedido")
        void aviso_tokenInvalido() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            p.setTokenPagoCripto("token-bueno");
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(org.springframework.security.access.AccessDeniedException.class,
                    () -> service.procesarAvisoCripto(77L, "1", "token-falso"));
            org.mockito.Mockito.verifyNoInteractions(coinGatePagos);
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PENDIENTE);
        }

        @Test
        @DisplayName("Un aviso válido toma el estado consultando a CoinGate: pagado")
        void aviso_pagado() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            p.setTokenPagoCripto("token-bueno");
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(coinGatePagos.obtenerOrden(77L)).thenReturn(orden("paid"));

            service.procesarAvisoCripto(77L, "1", "token-bueno");

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
        }

        @Test
        @DisplayName("Una orden vencida cancela el pedido (como un pago rechazado)")
        void verificar_vencido_cancela() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            p.setIdOrdenCripto(77L);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(coinGatePagos.obtenerOrden(77L)).thenReturn(orden("expired"));

            var r = service.verificarPago(1L);

            assertThat(r.pagoEncontrado()).isTrue();
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.RECHAZADO);
            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
        }

        @Test
        @DisplayName("Un aviso vencido que llega tarde no deshace un pago confirmado")
        void yaPagado_noSeDeshace() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PAGADO);
            p.setIdOrdenCripto(77L);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));
            when(coinGatePagos.obtenerOrden(77L)).thenReturn(orden("expired"));

            service.verificarPago(1L);

            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
        }

        @Test
        @DisplayName("Sin orden creada todavía, verificar no consulta a CoinGate")
        void verificar_sinOrden() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            var r = service.verificarPago(1L);

            assertThat(r.pagoEncontrado()).isFalse();
            org.mockito.Mockito.verifyNoInteractions(coinGatePagos);
        }

        @Test
        @DisplayName("El cajero no puede aceptar un pedido cripto sin pagar")
        void noSeAceptaSinPago() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PENDIENTE);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service.cambiarEstado(1L, Estado.EN_PROCESO));
            assertThat(ex.getMessage()).contains("criptomonedas");
        }

        @Test
        @DisplayName("Rechazar un pedido cripto pagado lo deja para devolver a mano")
        void rechazarPagado_quedaParaDevolver() {
            Pedido p = pedidoCripto(Estado.PENDIENTE, EstadoPago.PAGADO);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.rechazar(1L, "Sin stock", false);

            assertThat(p.getEstado()).isEqualTo(Estado.CANCELADO);
            assertThat(p.getReintegroPendiente()).isTrue();
            assertThat(p.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
            org.mockito.Mockito.verifyNoInteractions(mercadoPagoPagos, coinGatePagos);
        }
    }

    @Nested
    @DisplayName("Estados por rol e historial (tablas de Órdenes y Cocina)")
    class EstadosPorRol {
        private void loguear(com.aluracursos.buensaborbp.entity.Enums.Rol rol, String nombre) {
            Empleado e = Empleado.builder().nombre(nombre).apellido("Prueba").usuario("u").rol(rol).build();
            org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                    new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(e, null, e.getAuthorities()));
        }

        @org.junit.jupiter.api.AfterEach
        void salir() {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }

        @Test
        @DisplayName("El cocinero solo puede elegir Demorado o Listo")
        void cocinero() {
            Pedido p = pedido(1L, Estado.EN_PROCESO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            assertThat(service.estadosPermitidos(p, com.aluracursos.buensaborbp.entity.Enums.Rol.COCINERO))
                    .containsExactlyInAnyOrder(Estado.DEMORADO, Estado.PREPARADO);
        }

        @Test
        @DisplayName("El cajero acepta o rechaza un pendiente, y entrega solo retiros en el local")
        void cajero() {
            var cajero = com.aluracursos.buensaborbp.entity.Enums.Rol.CAJERO;
            Pedido pendiente = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            assertThat(service.estadosPermitidos(pendiente, cajero)).containsExactlyInAnyOrder(Estado.EN_PROCESO, Estado.CANCELADO);

            Pedido listoRetiro = pedido(2L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            assertThat(service.estadosPermitidos(listoRetiro, cajero)).containsExactly(Estado.ENTREGADO);

            Pedido listoDelivery = pedido(3L, Estado.PREPARADO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.DELIVERY);
            assertThat(service.estadosPermitidos(listoDelivery, cajero)).isEmpty();
        }

        @Test
        @DisplayName("Un cocinero no puede aceptar un pedido aunque la transición exista")
        void cocineroNoAcepta() {
            loguear(com.aluracursos.buensaborbp.entity.Enums.Rol.COCINERO, "Coco");
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            assertThrows(org.springframework.security.access.AccessDeniedException.class,
                    () -> service.cambiarEstado(1L, Estado.EN_PROCESO));
            assertThat(p.getEstado()).isEqualTo(Estado.PENDIENTE);
        }

        @Test
        @DisplayName("Cada cambio de estado queda en el historial con quién lo hizo")
        void historial() {
            loguear(com.aluracursos.buensaborbp.entity.Enums.Rol.COCINERO, "Coco");
            Pedido p = pedido(1L, Estado.EN_PROCESO, EstadoPago.PAGADO, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.cambiarEstado(1L, Estado.PREPARADO);

            assertThat(p.getHistorial()).hasSize(1);
            assertThat(p.getHistorial().get(0).getEstado()).isEqualTo(Estado.PREPARADO);
            assertThat(p.getHistorial().get(0).getUsuario()).isEqualTo("Coco Prueba");
        }

        @Test
        @DisplayName("Sin usuario (aviso de una pasarela) figura como Sistema")
        void sistema() {
            Pedido p = pedido(1L, Estado.PENDIENTE, EstadoPago.PENDIENTE, FormaPago.EFECTIVO, TipoEnvio.TAKE_AWAY);
            when(pedidoRepository.findById(1L)).thenReturn(Optional.of(p));

            service.cambiarEstado(1L, Estado.CANCELADO);

            assertThat(p.getHistorial().get(0).getUsuario()).isEqualTo("Sistema");
        }
    }
}
