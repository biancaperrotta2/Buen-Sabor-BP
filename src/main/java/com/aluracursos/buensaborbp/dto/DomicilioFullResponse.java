package com.aluracursos.buensaborbp.dto;

import java.math.BigDecimal;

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
