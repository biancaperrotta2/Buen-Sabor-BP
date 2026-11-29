package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Alta o edición de una dirección del cliente (figuras 14 y 15). Coordenadas = el punto que marca
// en el mapa; localidad es texto libre y opcional.
public record DomicilioRequest(
    @NotBlank(message = "La calle es obligatoria")
    @Size(max = 120, message = "La calle no puede tener más de 120 caracteres")
    String calle,

    @NotBlank(message = "El número es obligatorio")
    @Size(max = 10, message = "El número no puede tener más de 10 caracteres")
    String numero,

    String cp,

    @Size(max = 10, message = "El piso no puede tener más de 10 caracteres")
    String piso,

    @Size(max = 10, message = "El departamento no puede tener más de 10 caracteres")
    String nroDepto,

    @NotNull(message = "La ciudad es obligatoria")
    Long idCiudad,

    @Size(max = 200, message = "Las aclaraciones no pueden tener más de 200 caracteres")
    String aclaraciones,

    @NotBlank(message = "El alias es obligatorio (ej. Casa, Trabajo)")
    @Size(max = 40, message = "El alias no puede tener más de 40 caracteres")
    String alias,

    @Size(max = 80, message = "La localidad no puede tener más de 80 caracteres")
    String localidad,

    @NotNull(message = "Marcá la ubicación en el mapa")
    @DecimalMin(value = "-90", message = "Latitud inválida")
    @DecimalMax(value = "90", message = "Latitud inválida")
    Double latitud,

    @NotNull(message = "Marcá la ubicación en el mapa")
    @DecimalMin(value = "-180", message = "Longitud inválida")
    @DecimalMax(value = "180", message = "Longitud inválida")
    Double longitud
) {}
