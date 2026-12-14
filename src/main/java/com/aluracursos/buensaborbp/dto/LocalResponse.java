package com.aluracursos.buensaborbp.dto;

import java.time.LocalTime;

public record LocalResponse(
    String nombre,
    String direccion,
    LocalTime horarioApertura,
    LocalTime horarioCierre,
    boolean abiertoAhora,
    boolean abiertoManual
) {}
