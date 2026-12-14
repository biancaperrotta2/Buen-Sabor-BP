package com.aluracursos.buensaborbp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(length = 120)
    private String proveedor;

    @Column(length = 255)
    private String observaciones;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(length = 120)
    private String registradaPor;

    @OneToMany(mappedBy = "compra")
    @OrderBy("id ASC")
    @Builder.Default
    @ToString.Exclude
    private List<ExistenciaInsumo> items = new ArrayList<>();
}
