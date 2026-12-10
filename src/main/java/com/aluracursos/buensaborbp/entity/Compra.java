package com.aluracursos.buensaborbp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Una compra a un proveedor con varios insumos (sección "Compras" del panel). Cada renglón es una
// existencia de insumo común y corriente: suma al stock y actualiza el costo igual que si se la
// cargara desde la ficha del insumo. La compra solo las agrupa con su fecha y proveedor.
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
