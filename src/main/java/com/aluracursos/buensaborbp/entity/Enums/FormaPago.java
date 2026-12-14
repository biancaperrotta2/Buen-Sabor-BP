package com.aluracursos.buensaborbp.entity.Enums;

public enum FormaPago {
    EFECTIVO,
    MERCADO_PAGO,
    CRIPTO;

    public boolean esOnline() {
        return this == MERCADO_PAGO || this == CRIPTO;
    }
}
