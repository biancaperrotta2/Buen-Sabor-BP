package com.aluracursos.buensaborbp.service;

import java.util.Map;

public interface PasarelaCripto {

    record OrdenCripto(Long id, String status, String orderId, String paymentUrl) {}

    OrdenCripto crearOrden(Map<String, String> campos);

    OrdenCripto obtenerOrden(Long idOrden);
}
