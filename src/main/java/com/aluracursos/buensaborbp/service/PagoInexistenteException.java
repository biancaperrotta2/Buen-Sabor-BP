package com.aluracursos.buensaborbp.service;

public class PagoInexistenteException extends RuntimeException {
    public PagoInexistenteException(Long paymentId) {
        super("Mercado Pago no tiene ningún pago con id " + paymentId);
    }
}
