package com.aluracursos.buensaborbp.entity;

import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalTime horaEstimadaFinalizacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoPago estadoPago;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEnvio tipoEnvio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormaPago formaPago;

    @Column(nullable = false)
    private LocalDate fechaPedido;

    private BigDecimal costoTotal;

    private BigDecimal total;

    private BigDecimal gastosEnvio;

    private BigDecimal descuento;

    private String aclaracionDomicilio;

    @Column(length = 255)
    private String aclaraciones;

    @Column(length = 255)
    private String motivoCancelacion;

    private Long idOrdenCripto;
    private String urlPagoCripto;
    private String tokenPagoCripto;

    private java.time.LocalDateTime fechaPago;

    @Builder.Default
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC, id ASC")
    @lombok.EqualsAndHashCode.Exclude
    @lombok.ToString.Exclude
    private List<HistorialEstadoPedido> historial = new ArrayList<>();

    public void registrarEstado(Estado estadoNuevo, String usuario) {
        historial.add(HistorialEstadoPedido.builder()
                .pedido(this).estado(estadoNuevo).fecha(java.time.LocalDateTime.now()).usuario(usuario).build());
    }

    @PrePersist
    @PreUpdate
    void completarFechaPago() {
        if (estadoPago == EstadoPago.PAGADO && fechaPago == null) {
            fechaPago = java.time.LocalDateTime.now();
        }
    }

    @Builder.Default
    private Boolean reintegroPendiente = false;

    @Builder.Default
    @Column(nullable = false)
    @org.hibernate.annotations.ColumnDefault("false")
    private Boolean avisoCancelacionPendiente = false;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedido> detallePedidos = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "factura_id")
    private Factura factura;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "detalle_mercado_pago_id")
    private DetalleMercadoPago detalleMercadoPago;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_domicilio")
    private Domicilio domicilio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "repartidor_id")
    private Empleado repartidor;

    private String domicilioSnapshot;

    private Double latitudEntrega;
    private Double longitudEntrega;

    private static final BigDecimal PORCENTAJE_DESCUENTO_RETIRO_LOCAL = new BigDecimal("0.10");

    public void calcularTotal() {
        BigDecimal subtotalProductos = BigDecimal.ZERO;

        if (detallePedidos != null && !detallePedidos.isEmpty()) {
            for (DetallePedido detalle : detallePedidos) {
                if (detalle != null && detalle.getSubtotal() != null) {
                    subtotalProductos = subtotalProductos.add(detalle.getSubtotal());
                }
            }
        }

        BigDecimal total = subtotalProductos;

        if (tipoEnvio == TipoEnvio.TAKE_AWAY) {
            this.descuento = subtotalProductos.multiply(PORCENTAJE_DESCUENTO_RETIRO_LOCAL);
            total = total.subtract(this.descuento);
        } else {
            this.descuento = null;
        }

        if (tipoEnvio == TipoEnvio.DELIVERY && gastosEnvio != null) {
            total = total.add(gastosEnvio);
        }

        this.total = total;
    }

    public void demorar() {
        if (horaEstimadaFinalizacion != null) {
            this.horaEstimadaFinalizacion = horaEstimadaFinalizacion.plusMinutes(10);
        }
    }

    public void calcularCostoTotal() {
        if (detallePedidos == null || detallePedidos.isEmpty()) {
            this.costoTotal = BigDecimal.ZERO;
            return;
        }

        BigDecimal costo = BigDecimal.ZERO;

        for (DetallePedido detalle : detallePedidos) {
            if (detalle == null || detalle.getArticulo() == null) {
                continue;
            }
            
            Articulo articulo = detalle.getArticulo();
            BigDecimal costoUnitario = articulo.getPrecioCosto();

            if (costoUnitario == null) {
                throw new IllegalStateException("El artículo " + articulo.getNombre() + " no tiene precio de costo definido.");
            }

            costo = costo.add(costoUnitario.multiply(BigDecimal.valueOf(detalle.getCantidad())));
        }

        this.costoTotal = costo;
    }

    public void reservarStock() {
        if (detallePedidos == null || detallePedidos.isEmpty()) {
            return;
        }

        for (DetallePedido detalle : detallePedidos) {
            if (detalle == null || detalle.getArticulo() == null) {
                continue;
            }
            
            Articulo articulo = detalle.getArticulo();
            articulo.reservarStock(detalle.getCantidad(), articulo.getNombre());
        }
    }

    public void confirmarStock() {
        if (detallePedidos == null || detallePedidos.isEmpty()) {
            return;
        }

        for (DetallePedido detalle : detallePedidos) {
            if (detalle == null || detalle.getArticulo() == null) {
                continue;
            }
            
            Articulo articulo = detalle.getArticulo();
            articulo.confirmarStock(detalle.getCantidad());
        }
    }

    public void liberarStock() {
        if (detallePedidos == null || detallePedidos.isEmpty()) {
            return;
        }

        for (DetallePedido detalle : detallePedidos) {
            if (detalle == null || detalle.getArticulo() == null) {
                continue;
            }
            
            Articulo articulo = detalle.getArticulo();
            articulo.liberarStock(detalle.getCantidad());
        }
    }
}
