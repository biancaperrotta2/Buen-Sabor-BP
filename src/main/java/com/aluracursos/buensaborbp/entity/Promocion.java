package com.aluracursos.buensaborbp.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import com.aluracursos.buensaborbp.entity.Enums.TipoPromocion;

import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;


@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class Promocion extends Articulo {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoPromocion tipoPromocion;

    @Column(nullable = false)
    private LocalDate fechaDesde;

    @Column(nullable = false)
    private LocalDate fechaHasta;

    @Column(nullable = false)
    private LocalTime horaDesde;

    @Column(nullable = false)
    private LocalTime horaHasta;

    @Column(nullable = false)
    private String descripcionDescuento;

    @Column(precision = 10, scale = 2)
    private BigDecimal precioTotal;

    @Builder.Default
    @OneToMany(mappedBy = "articuloPromocion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PromocionDetalle> promocionDetalle = new ArrayList<>();

    /**
     * Imágenes específicas de la promoción.
     * Se usa un nombre distinto para evitar colisión con el campo
     * {@code imagenes} heredado de {@link Articulo}.
     */
    @Builder.Default
    @OneToMany(mappedBy = "promocion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ImagenPromocion> imagenesPromocion = new ArrayList<>();

    // ================== MÉTODOS DE CÁLCULO ================== //
    public void calcularPrecioCosto() {
        BigDecimal costoTotal = BigDecimal.ZERO;

        if (promocionDetalle == null || promocionDetalle.isEmpty()) {
            throw new IllegalStateException("La promoción debe tener al menos un detalle para calcular el costo");
        }

        for (PromocionDetalle detalle : promocionDetalle) {
            // unproxy: con un proxy de Articulo el instanceof de abajo daría falso para un insumo.
            Articulo articulo = (Articulo) org.hibernate.Hibernate.unproxy(detalle.getArticulos());
            if (articulo == null) {
                throw new IllegalStateException("El detalle de promoción debe tener un artículo asociado");
            }
            
            BigDecimal cantidad = BigDecimal.valueOf(detalle.getCantidad());

            if (articulo instanceof ArticuloInsumo insumo) {
                // Si es un insumo, convertimos la cantidad a la unidad base
                BigDecimal precioCosto = insumo.getPrecioCosto();
                if (precioCosto == null) {
                    throw new IllegalStateException("El insumo " + insumo.getNombre() + " no tiene precio de costo definido");
                }
                BigDecimal cantidadBase = BigDecimal.valueOf(insumo.convertirACantidadBase(cantidad.doubleValue()));
                BigDecimal precioPorCantidad = precioCosto.multiply(cantidadBase);
                costoTotal = costoTotal.add(precioPorCantidad);
            } else {
                // Si es manufacturado o promoción, multiplicamos costo por cantidad
                BigDecimal precioCosto = articulo.getPrecioCosto();
                if (precioCosto == null) {
                    throw new IllegalStateException("El artículo " + articulo.getNombre() + " no tiene precio de costo definido");
                }
                BigDecimal precioPorCantidad = precioCosto.multiply(cantidad);
                costoTotal = costoTotal.add(precioPorCantidad);
            }
        }
        setPrecioCosto(costoTotal);
    }

    public void calcularPrecioTotal() {
        BigDecimal ventaTotal = BigDecimal.ZERO;

        if (promocionDetalle == null || promocionDetalle.isEmpty()) {
            throw new IllegalStateException("La promoción debe tener al menos un detalle para calcular el precio total");
        }

        for (PromocionDetalle detalle : this.getPromocionDetalle()) {
            Articulo articulo = detalle.getArticulos();
            if (articulo == null) {
                throw new IllegalStateException("El detalle de promoción debe tener un artículo asociado");
            }
            
            BigDecimal precio = articulo.getPrecioVenta();
            if (precio == null) {
                throw new IllegalStateException("El artículo " + articulo.getNombre() + " no tiene precio de venta definido");
            }
            
            BigDecimal cantidad = BigDecimal.valueOf(detalle.getCantidad());
            BigDecimal precioPorCantidad = precio.multiply(cantidad);
            ventaTotal = ventaTotal.add(precioPorCantidad);
        }
        setPrecioTotal(ventaTotal);
    }

    public void calcularPrecioVenta(BigDecimal precioVentaManual) {
        if (precioVentaManual != null) {
            // Precio definido manualmente por el usuario
            setPrecioVenta(precioVentaManual);
        } else {
            // Si no se define manualmente, usar la suma total de los artículos
            if (getPrecioTotal() == null) {
                calcularPrecioTotal(); // aseguramos tener el valor calculado
            }
            setPrecioVenta(getPrecioTotal());
        }
    }

    // ================== MANEJO DE STOCK ================== //

    @Override
    public boolean hayStockPara(double cantidad) {
        return getPromocionDetalle().stream()
                .allMatch(d -> d.getArticulos() != null && d.getArticulos().hayStockPara(d.getCantidad() * cantidad));
    }

    // Cada componente recibe la cantidad tal como está escrita en la promo (ej. 500 de un insumo en
    // gramos) y la convierte él mismo a su unidad base, igual que hace un plato con su receta.
    // Antes la promo convertía y el insumo volvía a convertir (500 g se reservaban como 0,0005 kg).
    // Llamar al método del componente (en vez de preguntar "instanceof") también funciona si
    // Hibernate entrega el componente como proxy de Articulo, donde instanceof da falso siempre.
    @Override
    public void reservarStock(double cantidad, String articuloPadreNombre) {
        for (PromocionDetalle detalle : this.getPromocionDetalle()) {
            componente(detalle).reservarStock(detalle.getCantidad() * cantidad, articuloPadreNombre);
        }
    }

    @Override
    public void liberarStock(double cantidad) {
        for (PromocionDetalle detalle : this.getPromocionDetalle()) {
            componente(detalle).liberarStock(detalle.getCantidad() * cantidad);
        }
    }

    @Override
    public void confirmarStock(double cantidad) {
        for (PromocionDetalle detalle : this.getPromocionDetalle()) {
            componente(detalle).confirmarStock(detalle.getCantidad() * cantidad);
        }
    }

    private Articulo componente(PromocionDetalle detalle) {
        if (detalle.getArticulos() == null) {
            throw new IllegalStateException("La promoción " + getNombre() + " tiene un ítem sin artículo");
        }
        return detalle.getArticulos();
    }
}

