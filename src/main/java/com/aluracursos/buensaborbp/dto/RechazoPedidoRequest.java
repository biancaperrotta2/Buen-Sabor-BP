package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RechazoPedidoRequest(
    @NotBlank(message = "Escribí el motivo del rechazo")
    @Size(max = 255, message = "El motivo no puede superar los 255 caracteres")
    String motivo,

    boolean reintegroManual
) {}
