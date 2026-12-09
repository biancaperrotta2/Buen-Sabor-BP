package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.entity.Pedido;
import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.dto.PedidoBaseResponse;
import com.aluracursos.buensaborbp.dto.PedidoCajaResponse;
import com.aluracursos.buensaborbp.dto.PedidoCocinaResponse;
import com.aluracursos.buensaborbp.dto.PedidoEntregaResponse;
import com.aluracursos.buensaborbp.dto.PedidoFullResponse;
import com.aluracursos.buensaborbp.dto.PedidoRequest;
import com.aluracursos.buensaborbp.dto.PreferenciaPagoResponse;
import java.util.List;

public interface PedidoService extends BaseService<Pedido, Long> {
    PedidoFullResponse crearPedido(PedidoRequest request);
    PedidoFullResponse buscarPedidoPorId(Long id);
    PedidoFullResponse cambiarEstado(Long id, Estado nuevoEstado);

    PedidoFullResponse rechazar(Long id, String motivo, boolean reintegroManual);

    // El cliente cerró el aviso de "tu pedido fue cancelado".
    void marcarAvisoCancelacionVisto(Long pedidoId);

    // Tabla de Órdenes (cajero/admin) y de Cocina, con búsqueda + paginado + orden.
    com.aluracursos.buensaborbp.dto.PageResponse<com.aluracursos.buensaborbp.dto.PedidoTablaResponse> listarOrdenes(
            Estado estado, String busqueda, org.springframework.data.domain.Pageable pageable);

    com.aluracursos.buensaborbp.dto.PageResponse<com.aluracursos.buensaborbp.dto.PedidoTablaResponse> listarCocinaTabla(
            String busqueda, org.springframework.data.domain.Pageable pageable);

    // Diálogo de una orden (Detalles + Productos), con los estados que puede elegir quien lo pide.
    com.aluracursos.buensaborbp.dto.PedidoGestionResponse obtenerGestion(Long id);

    // Rechazados con el reintegro de Mercado Pago pendiente (se devuelve desde el panel de MP).
    List<PedidoCajaResponse> listarReintegrosPendientes();

    // El cajero ya devolvió el pago desde el panel de Mercado Pago.
    PedidoFullResponse marcarReintegrado(Long id);

    // Retorna la lista optimizada para el Cocinero
    List<PedidoCocinaResponse> listarParaCocina();

    List<PedidoBaseResponse> historialCliente(Long clienteId);

    // Crea la preferencia de pago en Mercado Pago para este pedido y devuelve el link de checkout.
    PreferenciaPagoResponse crearPreferenciaPago(Long pedidoId);

    // Llamado por el webhook: consulta el pago en Mercado Pago y actualiza el estado del pedido.
    void procesarNotificacionPago(Long paymentId);
    com.aluracursos.buensaborbp.dto.VerificacionPagoResponse verificarPago(Long pedidoId);

    // Hora estimada para lo que hay en el carrito, antes de crear el pedido (misma fórmula).
    com.aluracursos.buensaborbp.dto.EstimacionResponse estimarHora(com.aluracursos.buensaborbp.dto.EstimacionRequest request);

    // Crea (o reutiliza, si sigue abierta) la orden en la pasarela cripto y devuelve su link de pago.
    com.aluracursos.buensaborbp.dto.PagoCriptoResponse crearPagoCripto(Long pedidoId);

    // Aviso de la pasarela cripto (webhook de CoinGate o la pasarela simulada). Se valida el token y
    // se vuelve a consultar la orden a la pasarela antes de tocar el pedido (no se confía en el aviso).
    void procesarAvisoCripto(Long idOrden, String idPedido, String token);

    // --- Flujo de repartidor ---

    // Pedidos PREPARADO + DELIVERY que todavía no tomó ningún repartidor.
    List<PedidoEntregaResponse> listarDisponiblesParaEnvio();

    List<PedidoEntregaResponse> misEntregas(Long repartidorId);

    // El repartidor autenticado toma un pedido del pool: lo asigna a sí mismo y pasa a EN_CAMINO.
    PedidoFullResponse tomarPedido(Long pedidoId, Long repartidorId);

    // Cierra la entrega: EN_CAMINO -> ENTREGADO. Solo el repartidor asignado (o un admin).
    PedidoFullResponse marcarEntregado(Long pedidoId);

    // --- Flujo de cajero ---

    // Pedidos recién ingresados que el cajero todavía no aceptó (cualquier tipo de envío).
    List<PedidoCajaResponse> listarPendientes();

    // Pedidos PREPARADO + TAKE_AWAY: listos para entregar y cobrar en el mostrador.
    List<PedidoCajaResponse> listarParaEntregarEnLocal();

    // Confirma que se cobró en efectivo (cajero en el mostrador o repartidor en la puerta).
    // Paso explícito y separado de marcar la entrega; un pedido con Mercado Pago nunca pasa
    // por acá, ese pago lo confirma el webhook. Si el pedido ya está ENTREGADO, factura sola.
    PedidoFullResponse confirmarCobroEfectivo(Long pedidoId);
}