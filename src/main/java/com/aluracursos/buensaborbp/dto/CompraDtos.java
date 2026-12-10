package com.aluracursos.buensaborbp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Sección "Compras": alta de una compra con varios insumos y su historial.
public final class CompraDtos {

    private CompraDtos() {}

    // cantidad en la unidad que el insumo tiene elegida; costoUnitario por unidad base (ej. $ por
    // kg), igual que en "Añadir existencia".
    public record ItemRequest(
            @NotNull(message = "Elegí el insumo") Long insumoId,
            @NotNull(message = "La cantidad es obligatoria") @Positive(message = "La cantidad debe ser mayor a 0") Double cantidad,
            @NotNull(message = "El costo unitario es obligatorio") @Positive(message = "El costo unitario debe ser mayor a 0") BigDecimal costoUnitario,
            @NotNull(message = "La fecha de vencimiento es obligatoria") LocalDate fechaVencimiento
    ) {}

    public record CompraRequest(
            LocalDate fecha,
            @Size(max = 120, message = "El proveedor no puede tener más de 120 caracteres") String proveedor,
            @Size(max = 255, message = "Las observaciones no pueden tener más de 255 caracteres") String observaciones,
            @NotEmpty(message = "Agregá al menos un insumo") List<@Valid ItemRequest> items
    ) {}

    public record ItemResponse(Long existenciaId, Long insumoId, String insumo, String unidad, Double cantidad,
                               BigDecimal costoUnitario, BigDecimal costoTotal, LocalDate fechaVencimiento) {}

    public record CompraResponse(Long id, LocalDate fecha, String proveedor, String observaciones,
                                 LocalDateTime fechaRegistro, String registradaPor, BigDecimal total,
                                 List<ItemResponse> items) {}
}
