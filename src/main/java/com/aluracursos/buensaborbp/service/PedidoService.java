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

    void marcarAvisoCancelacionVisto(Long pedidoId);

    com.aluracursos.buensaborbp.dto.PageResponse<com.aluracursos.buensaborbp.dto.PedidoTablaResponse> listarOrdenes(
            Estado estado, String busqueda, org.springframework.data.domain.Pageable pageable);

    com.aluracursos.buensaborbp.dto.PageResponse<com.aluracursos.buensaborbp.dto.PedidoTablaResponse> listarCocinaTabla(
            String busqueda, org.springframework.data.domain.Pageable pageable);

    com.aluracursos.buensaborbp.dto.PedidoGestionResponse obtenerGestion(Long id);

    List<PedidoCajaResponse> listarReintegrosPendientes();

    PedidoFullResponse marcarReintegrado(Long id);

    List<PedidoCocinaResponse> listarParaCocina();

    List<PedidoBaseResponse> historialCliente(Long clienteId);

    PreferenciaPagoResponse crearPreferenciaPago(Long pedidoId);

    void procesarNotificacionPago(Long paymentId);
    com.aluracursos.buensaborbp.dto.VerificacionPagoResponse verificarPago(Long pedidoId);

    com.aluracursos.buensaborbp.dto.EstimacionResponse estimarHora(com.aluracursos.buensaborbp.dto.EstimacionRequest request);

    com.aluracursos.buensaborbp.dto.PagoCriptoResponse crearPagoCripto(Long pedidoId);

    void procesarAvisoCripto(Long idOrden, String idPedido, String token);

    List<PedidoEntregaResponse> listarDisponiblesParaEnvio();

    List<PedidoEntregaResponse> misEntregas(Long repartidorId);

    PedidoFullResponse tomarPedido(Long pedidoId, Long repartidorId);

    PedidoFullResponse marcarEntregado(Long pedidoId);

    List<PedidoCajaResponse> listarPendientes();

    List<PedidoCajaResponse> listarParaEntregarEnLocal();

    PedidoFullResponse confirmarCobroEfectivo(Long pedidoId);
}