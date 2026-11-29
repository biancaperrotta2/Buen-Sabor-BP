package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

// Respuesta al crear o editar una dirección: mismos campos que DomicilioBaseResponse, así el
// frontend la puede seleccionar en el carrito o mostrar en "Mis direcciones" sin volver a pedirla.
public record DomicilioFullResponse(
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
