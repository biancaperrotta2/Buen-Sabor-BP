package com.aluracursos.buensaborbp.entity;

import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Long id;

    @Column(nullable = false)
    private String denominacion;

    @Builder.Default
    @Column(nullable = false)
    private Boolean activo = true;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20) not null default 'PRODUCTO'")
    private TipoCategoria tipo = TipoCategoria.PRODUCTO;

    @Builder.Default
    @Column(columnDefinition = "bit not null default 1")
    private Boolean publico = true;

    @Column(length = 500)
    private String imagenUrl;

    @JsonBackReference
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_padre_id")
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Categoria categoriaPadre;

    @OneToMany(mappedBy = "categoriaPadre", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Set<Categoria> subcategorias;

    public void exigirTipo(TipoCategoria esperado, String queSeGuarda) {
        TipoCategoria actual = tipo != null ? tipo : TipoCategoria.PRODUCTO;
        if (actual != esperado) {
            throw new IllegalArgumentException("La categoría \"" + denominacion + "\" es de "
                    + nombreTipo(actual) + "; " + queSeGuarda + " va en una categoría de " + nombreTipo(esperado) + ".");
        }
    }

    private static String nombreTipo(TipoCategoria t) {
        return switch (t) {
            case INSUMO -> "Insumos";
            case SEMIELABORADO -> "Semielaborados";
            default -> "Productos";
        };
    }

    public boolean esVisibleEnCatalogo() {
        for (Categoria c = this; c != null; c = c.getCategoriaPadre()) {
            if (Boolean.FALSE.equals(c.getActivo()) || Boolean.FALSE.equals(c.getPublico())) {
                return false;
            }
        }
        return true;
    }
}
