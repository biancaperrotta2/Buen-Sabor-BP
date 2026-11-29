package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.entity.Articulo;
import com.aluracursos.buensaborbp.entity.ArticuloInsumo;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturado;
import com.aluracursos.buensaborbp.entity.Promocion;
import com.aluracursos.buensaborbp.repository.ArticuloRepository;
import com.aluracursos.buensaborbp.repository.PromocionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Desactivar / Activar productos e insumos: solo el flag activo, y no si está en un combo activo.
@ExtendWith(MockitoExtension.class)
class ActivacionArticuloServiceTest {

    @Mock private ArticuloRepository articuloRepository;
    @Mock private PromocionRepository promocionRepository;
    private ActivacionArticuloService service;

    @BeforeEach
    void setUp() {
        service = new ActivacionArticuloService(articuloRepository, promocionRepository);
    }

    private <T extends Articulo> T conId(T articulo, long id) {
        articulo.setId(id);
        articulo.setNombre("Artículo " + id);
        articulo.setActivo(true);
        lenient().when(articuloRepository.findById(id)).thenReturn(Optional.of(articulo));
        return articulo;
    }

    private Promocion combo(String nombre, boolean activo) {
        Promocion p = new Promocion();
        p.setNombre(nombre);
        p.setActivo(activo);
        return p;
    }

    @Test
    @DisplayName("Desactiva un producto que no está en ningún combo activo (los inactivos no cuentan)")
    void desactiva() {
        ArticuloManufacturado pizza = conId(new ArticuloManufacturado(), 1L);
        when(promocionRepository.findQueIncluyenArticulo(1L)).thenReturn(List.of(combo("Combo Prueba", false)));

        service.cambiarActivo(1L, false, ArticuloManufacturado.class);

        assertThat(pizza.getActivo()).isFalse();
        verify(articuloRepository).save(pizza);
    }

    @Test
    @DisplayName("No desactiva si está en un combo activo, y dice cuál")
    void comboActivo() {
        ArticuloManufacturado clasica = conId(new ArticuloManufacturado(), 2L);
        when(promocionRepository.findQueIncluyenArticulo(2L)).thenReturn(List.of(combo("Combo Clásico", true)));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.cambiarActivo(2L, false, ArticuloManufacturado.class));
        assertThat(ex.getMessage()).contains("Combo Clásico");
        assertThat(clasica.getActivo()).isTrue();
        verify(articuloRepository, never()).save(any());
    }

    @Test
    @DisplayName("Desactivar y reactivar un insumo que se vende directo no le cambia el \"se vende directo\"")
    void insumoConservaEsVendible() {
        ArticuloInsumo cerveza = conId(new ArticuloInsumo(), 3L);
        cerveza.setEsVendible(true);
        when(promocionRepository.findQueIncluyenArticulo(3L)).thenReturn(List.of());

        service.cambiarActivo(3L, false, ArticuloInsumo.class);
        service.cambiarActivo(3L, true, ArticuloInsumo.class);

        assertThat(cerveza.getActivo()).isTrue();
        assertThat(cerveza.getEsVendible()).isTrue();
    }

    @Test
    @DisplayName("Un insumo no se puede tocar por la URL de productos (ni al revés)")
    void tipoEquivocado() {
        conId(new ArticuloInsumo(), 4L);
        assertThrows(EntityNotFoundException.class, () -> service.cambiarActivo(4L, false, ArticuloManufacturado.class));
    }
}
