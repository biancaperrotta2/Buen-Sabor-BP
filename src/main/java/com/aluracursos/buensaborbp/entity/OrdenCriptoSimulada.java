package com.aluracursos.buensaborbp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrdenCriptoSimulada {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long idPedido;

    @Column(nullable = false)
    private BigDecimal montoUsd;

    @Column(nullable = false, length = 30)
    private String estado;

    private String token;

    private String callbackUrl;
    private String successUrl;
    private String cancelUrl;

    @Column(length = 10)
    private String moneda;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;
}
