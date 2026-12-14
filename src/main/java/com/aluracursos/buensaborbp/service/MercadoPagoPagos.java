package com.aluracursos.buensaborbp.service;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.payment.PaymentRefundClient;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.net.MPSearchRequest;
import com.mercadopago.resources.payment.Payment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

// Implementación con Mercado Pago
@Component
public class MercadoPagoPagos {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MercadoPagoPagos.class);

    // Método para obtener pago
    public Payment obtener(Long paymentId) {
        try {
            return new PaymentClient().get(paymentId);
        } catch (MPApiException e) {
            if (e.getStatusCode() == 404) {
                throw new PagoInexistenteException(paymentId);
            }
            throw new IllegalStateException("No se pudo consultar el pago " + paymentId + " en Mercado Pago: "
                    + e.getApiResponse().getContent(), e);
        } catch (MPException e) {
            throw new IllegalStateException("No se pudo consultar el pago " + paymentId + " en Mercado Pago: " + e.getMessage(), e);
        }
    }

    // Método para reintegrar pago
    public void reintegrar(Long paymentId) {
        try {
            new PaymentRefundClient().refund(paymentId);
            log.info("Reintegro total pedido a MP para el pago {}", paymentId);
        } catch (MPApiException e) {
            throw new IllegalStateException("Mercado Pago no pudo reintegrar el pago " + paymentId + ": "
                    + e.getApiResponse().getContent(), e);
        } catch (MPException e) {
            throw new IllegalStateException("Mercado Pago no pudo reintegrar el pago " + paymentId + ": " + e.getMessage(), e);
        }
    }

    // Método para buscar por pedido
    public List<Payment> buscarPorPedido(Long pedidoId) {
        MPSearchRequest busqueda = MPSearchRequest.builder()
                .limit(30)
                .offset(0)
                .filters(Map.of("external_reference", pedidoId.toString()))
                .build();
        try {
            List<Payment> resultados = new PaymentClient().search(busqueda).getResults();
            if (resultados == null) return List.of();
            List<Payment> delPedido = resultados.stream()
                    .filter(p -> pedidoId.toString().equals(p.getExternalReference()))
                    .toList();
            if (delPedido.size() != resultados.size()) {
                log.warn("Búsqueda de pagos del pedido {}: MP devolvió {} pagos, {} de otros pedidos (descartados)",
                        pedidoId, resultados.size(), resultados.size() - delPedido.size());
            }
            log.info("Pagos en MP del pedido {}: {}", pedidoId, delPedido.stream()
                    .map(p -> p.getId() + "=" + p.getStatus() + "@" + p.getDateCreated())
                    .toList());
            return delPedido;
        } catch (MPApiException e) {
            throw new IllegalStateException("No se pudo consultar los pagos del pedido " + pedidoId + " en Mercado Pago: "
                    + e.getApiResponse().getContent(), e);
        } catch (MPException e) {
            throw new IllegalStateException("No se pudo consultar los pagos del pedido " + pedidoId + " en Mercado Pago: " + e.getMessage(), e);
        }
    }
}
