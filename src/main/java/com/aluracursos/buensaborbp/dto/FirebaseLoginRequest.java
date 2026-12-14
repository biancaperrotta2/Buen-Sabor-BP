package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.NotBlank;

public record FirebaseLoginRequest(
    @NotBlank(message = "El idToken es obligatorio")
    String idToken
) {}
