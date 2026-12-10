package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.CompraDtos.CompraRequest;
import com.aluracursos.buensaborbp.dto.CompraDtos.CompraResponse;
import com.aluracursos.buensaborbp.dto.CompraDtos.ItemRequest;
import com.aluracursos.buensaborbp.dto.ExistenciaInsumoRequest;
import com.aluracursos.buensaborbp.entity.ArticuloInsumo;
import com.aluracursos.buensaborbp.entity.Compra;
import com.aluracursos.buensaborbp.entity.Enums.UnidadMedidaEnum;
import com.aluracursos.buensaborbp.entity.ExistenciaInsumo;
import com.aluracursos.buensaborbp.repository.CompraRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Sección "Compras": cada renglón se carga como una existencia normal, asociada a la compra.
@ExtendWith(MockitoExtension.class)
class CompraServiceTest {

    @Mock private CompraRepository compraRepository;
    @Mock private ExistenciaInsumoService existenciaService;

    private CompraService service;
    private final LocalDate hoy = LocalDate.now();

    @BeforeEach
    void setUp() {
        service = new CompraService(compraRepository, existenciaService);
        lenient().when(compraRepository.save(any(Compra.class))).thenAnswer(inv -> {
            Compra c = inv.getArgument(0);
            c.setId(7L);
            return c;
        });
    }

    private ExistenciaInsumo existencia(long insumoId, String nombre, UnidadMedidaEnum unidad, double cantidadBase, long costo) {
        ArticuloInsumo insumo = ArticuloInsumo.builder().id(insumoId).nombre(nombre).unidadMedidaEnum(unidad).build();
        return ExistenciaInsumo.builder().id(insumoId * 10).insumo(insumo).cantidad(cantidadBase)
                .costoUnitario(BigDecimal.valueOf(costo)).fechaCompra(hoy).fechaVencimiento(hoy.plusMonths(1)).build();
    }

    @Test
    @DisplayName("Una compra con dos insumos carga dos existencias con la fecha de la compra y suma el total")
    void registrar_cargaCadaRenglon() {
        when(existenciaService.crearParaCompra(eq(1L), any(), any()))
                .thenReturn(existencia(1L, "Carne molida", UnidadMedidaEnum.GR, 5.0, 8000));
        when(existenciaService.crearParaCompra(eq(2L), any(), any()))
                .thenReturn(existencia(2L, "Pan de papa", UnidadMedidaEnum.UNIDAD, 50.0, 300));

        CompraResponse r = service.registrar(new CompraRequest(hoy.minusDays(1), "  Frigorífico Cuyo ", "", List.of(
                new ItemRequest(1L, 5000.0, BigDecimal.valueOf(8000), hoy.plusDays(10)),
                new ItemRequest(2L, 50.0, BigDecimal.valueOf(300), hoy.plusDays(5)))));

        ArgumentCaptor<ExistenciaInsumoRequest> pedido = ArgumentCaptor.forClass(ExistenciaInsumoRequest.class);
        verify(existenciaService, times(2)).crearParaCompra(any(), pedido.capture(), any(Compra.class));
        assertThat(pedido.getAllValues()).allMatch(p -> p.fechaCompra().equals(hoy.minusDays(1)));
        assertThat(r.id()).isEqualTo(7L);
        assertThat(r.proveedor()).isEqualTo("Frigorífico Cuyo");
        assertThat(r.observaciones()).isNull();
        assertThat(r.items()).hasSize(2);
        assertThat(r.items().get(0).cantidad()).isEqualTo(5000.0);
        assertThat(r.total()).isEqualByComparingTo("55000"); // 5 kg × 8000 + 50 × 300
    }

    @Test
    @DisplayName("Un insumo repetido en la misma compra se rechaza sin guardar nada")
    void registrar_insumoRepetido() {
        CompraRequest request = new CompraRequest(hoy, null, null, List.of(
                new ItemRequest(1L, 1.0, BigDecimal.ONE, hoy.plusDays(1)),
                new ItemRequest(1L, 2.0, BigDecimal.ONE, hoy.plusDays(1))));

        assertThrows(IllegalArgumentException.class, () -> service.registrar(request));
        verifyNoInteractions(existenciaService);
        verify(compraRepository, never()).save(any());
    }
}
