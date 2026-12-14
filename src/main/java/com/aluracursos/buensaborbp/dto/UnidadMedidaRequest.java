package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.NotBlank;

public record UnidadMedidaRequest(
    @NotBlank(message = "La denominación es obligatoria")
    String denominacion,

    @NotBlank(message = "La abreviatura es obligatoria")
    String abreviatura
) {}
