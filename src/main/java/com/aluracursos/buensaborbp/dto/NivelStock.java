package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Articulo;
import com.aluracursos.buensaborbp.entity.ArticuloInsumo;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturado;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturadoDetalle;
import org.hibernate.Hibernate;

// "Disponibilidad" con colores (enunciado, tablas de Catálogo, Semielaborados e Insumos; también
// el gráfico de Stock del panel). Regla elegida por la usuaria el 2026-11-29, proporcional al
// rango entre mínimo y máximo (la anterior, "30 unidades sobre el mínimo", medía en kilos/litros
// y dejaba casi todo en amarillo):
// - AGOTADO (rojo): el stock está en el mínimo o por debajo.
// - ULTIMAS (amarillo): está en el primer cuarto entre mínimo y máximo.
// - SUFICIENTE (verde): de ahí para arriba.
public enum NivelStock {
    SUFICIENTE,
    ULTIMAS,
    AGOTADO;

    // Qué parte del rango mínimo→máximo cuenta como "últimas unidades".
    private static final double FRACCION_ULTIMAS = 0.25;

    public static NivelStock de(Double stockActual, Double stockMinimo, Double stockMaximo) {
        double actual = stockActual != null ? stockActual : 0.0;
        double minimo = stockMinimo != null ? stockMinimo : 0.0;
        if (actual <= minimo) {
            return AGOTADO;
        }
        // Sin un máximo mayor al mínimo no hay rango para medir: alcanza con superar el mínimo.
        if (stockMaximo == null || stockMaximo <= minimo) {
            return SUFICIENTE;
        }
        double limiteUltimas = minimo + (stockMaximo - minimo) * FRACCION_ULTIMAS;
        return actual < limiteUltimas ? ULTIMAS : SUFICIENTE;
    }

    // Un producto del catálogo no tiene stock propio: su color es el del peor ingrediente
    // (insumo o semielaborado) de la receta, y rojo si no alcanza para preparar ni uno.
    // null = no tiene receta cargada, así que no controla stock ("Sin receta").
    public static NivelStock deProducto(ArticuloManufacturado producto) {
        if (Boolean.TRUE.equals(producto.getEsSemielaborado())) {
            producto.actualizarStockDesdeExistencias(java.time.LocalDate.now());
            return de(producto.getStockActual(), producto.getStockMinimo(), producto.getStockMaximo());
        }
        if (producto.getArticuloManufacturadoDetalles() == null || producto.getArticuloManufacturadoDetalles().isEmpty()) {
            return null;
        }
        // Primero: ¿alcanza para hacer uno? (además refresca el stock de los semielaborados).
        if (!producto.hayStockPara(1)) {
            return AGOTADO;
        }
        NivelStock peor = SUFICIENTE;
        for (ArticuloManufacturadoDetalle detalle : producto.getArticuloManufacturadoDetalles()) {
            NivelStock nivel = deComponente(detalle.getComponente());
            if (nivel != null && nivel.ordinal() > peor.ordinal()) {
                peor = nivel;
            }
        }
        return peor;
    }

    private static NivelStock deComponente(Articulo componente) {
        Object real = componente == null ? null : Hibernate.unproxy(componente);
        if (real instanceof ArticuloInsumo insumo) {
            return de(insumo.getStockActual(), insumo.getStockMinimo(), insumo.getStockMaximo());
        }
        if (real instanceof ArticuloManufacturado semi && Boolean.TRUE.equals(semi.getEsSemielaborado())) {
            return de(semi.getStockActual(), semi.getStockMinimo(), semi.getStockMaximo());
        }
        return null;
    }
}
