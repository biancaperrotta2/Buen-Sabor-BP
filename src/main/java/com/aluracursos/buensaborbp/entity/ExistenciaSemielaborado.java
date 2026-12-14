package com.aluracursos.buensaborbp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExistenciaSemielaborado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semielaborado_id")
    @ToString.Exclude
    private ArticuloManufacturado semielaborado;

    @Column(nullable = false)
    private LocalDate fechaElaboracion;

    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Column(nullable = false)
    private Double cantidad;

    @Column(nullable = false)
    private Double cantidadRestante;

    @Column(precision = 15, scale = 2)
    private BigDecimal costoUnitario;

    @Builder.Default
    @Column(columnDefinition = "bit not null default 0")
    private Boolean descartado = false;

    public boolean estaVencido(LocalDate hoy) {
        return fechaVencimiento.isBefore(hoy);
    }

    public boolean estaVigente(LocalDate hoy) {
        return !Boolean.TRUE.equals(descartado) && !estaVencido(hoy) && cantidadRestante > 0;
    }

    public boolean sinUsar() {
        return Double.compare(cantidadRestante, cantidad) == 0;
    }
}
