package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

// Una dirección del cliente: tarjetas de "Mis direcciones" (figura 12), selector del carrito y
// datos para abrir el formulario de edición (figura 15).
public record DomicilioBaseResponse(
    Long id,
    String alias,
    String calle,
    String numero,
    String piso,
    String departamento,
    String localidad,
    Long idCiudad,
    String ciudad,
    String aclaraciones,
    Double latitud,
    Double longitud,
    BigDecimal costoEnvio
) {}
