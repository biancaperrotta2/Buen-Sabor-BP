package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.ArticuloInsumo;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturado;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturadoDetalle;
import com.aluracursos.buensaborbp.entity.Enums.UnidadMedidaEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

// Semáforo de disponibilidad: proporcional al rango mínimo→máximo, y para un producto el color
// de su peor ingrediente.
class NivelStockTest {

    @Nested
    class Regla {
        @Test
        @DisplayName("Rojo en el mínimo o por debajo")
        void agotado() {
            assertThat(NivelStock.de(3.0, 3.0, 10.0)).isEqualTo(NivelStock.AGOTADO);
            assertThat(NivelStock.de(1.5, 5.0, 10.0)).isEqualTo(NivelStock.AGOTADO);
            assertThat(NivelStock.de(null, 0.0, 10.0)).isEqualTo(NivelStock.AGOTADO);
        }

        @Test
        @DisplayName("Amarillo en el primer cuarto del rango (mín 3, máx 10: hasta 4,75)")
        void ultimas() {
            assertThat(NivelStock.de(3.1, 3.0, 10.0)).isEqualTo(NivelStock.ULTIMAS);
            assertThat(NivelStock.de(4.7, 3.0, 10.0)).isEqualTo(NivelStock.ULTIMAS);
        }

        @Test
        @DisplayName("Verde desde el cuarto del rango para arriba, aunque sean pocos kilos")
        void suficiente() {
            assertThat(NivelStock.de(4.75, 3.0, 10.0)).isEqualTo(NivelStock.SUFICIENTE);
            assertThat(NivelStock.de(5.0, 3.0, 10.0)).isEqualTo(NivelStock.SUFICIENTE);
            assertThat(NivelStock.de(12.0, 3.0, 10.0)).isEqualTo(NivelStock.SUFICIENTE);
        }

        @Test
        @DisplayName("Sin máximo (o máximo no mayor al mínimo) alcanza con superar el mínimo")
        void sinRango() {
            assertThat(NivelStock.de(3.5, 3.0, null)).isEqualTo(NivelStock.SUFICIENTE);
            assertThat(NivelStock.de(3.5, 3.0, 3.0)).isEqualTo(NivelStock.SUFICIENTE);
        }
    }

    @Nested
    class Producto {
        private ArticuloInsumo insumo(String nombre, double actual, double min, double max) {
            return ArticuloInsumo.builder().nombre(nombre).unidadMedidaEnum(UnidadMedidaEnum.KG)
                    .precioVenta(BigDecimal.ONE).precioCosto(BigDecimal.ONE)
                    .stockActual(actual).stockMinimo(min).stockMaximo(max).stockReservado(0.0).build();
        }

        private ArticuloManufacturado plato(ArticuloInsumo... componentes) {
            ArticuloManufacturado plato = ArticuloManufacturado.builder().nombre("Plato").unidadMedidaEnum(UnidadMedidaEnum.UNIDAD)
                    .precioVenta(BigDecimal.TEN).descripcion("d").preparacion("p").esSemielaborado(false)
                    .articuloManufacturadoDetalles(new ArrayList<>()).existencias(new ArrayList<>()).build();
            for (ArticuloInsumo c : componentes) {
                plato.getArticuloManufacturadoDetalles().add(ArticuloManufacturadoDetalle.builder()
                        .articuloManufacturado(plato).componente(c).cantidad(0.1).build());
            }
            return plato;
        }

        @Test
        @DisplayName("Todos los ingredientes bien: verde")
        void todosBien() {
            assertThat(NivelStock.deProducto(plato(insumo("A", 8, 1, 10), insumo("B", 9, 2, 10))))
                    .isEqualTo(NivelStock.SUFICIENTE);
        }

        @Test
        @DisplayName("Un ingrediente en amarillo vuelve amarillo al producto")
        void unoEnAmarillo() {
            assertThat(NivelStock.deProducto(plato(insumo("A", 8, 1, 10), insumo("B", 2.5, 2, 10))))
                    .isEqualTo(NivelStock.ULTIMAS);
        }

        @Test
        @DisplayName("Un ingrediente en su mínimo vuelve rojo al producto, aunque alcance para uno")
        void unoEnElMinimo() {
            assertThat(NivelStock.deProducto(plato(insumo("A", 8, 1, 10), insumo("B", 2, 2, 10))))
                    .isEqualTo(NivelStock.AGOTADO);
        }

        @Test
        @DisplayName("Si no alcanza para preparar uno: rojo")
        void noAlcanza() {
            assertThat(NivelStock.deProducto(plato(insumo("A", 0.05, 0, 10)))).isEqualTo(NivelStock.AGOTADO);
        }

        @Test
        @DisplayName("Sin receta: null (la tabla muestra \"Sin receta\")")
        void sinReceta() {
            assertThat(NivelStock.deProducto(plato())).isNull();
        }
    }
}
