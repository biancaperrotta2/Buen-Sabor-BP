package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.entity.Articulo;
import com.aluracursos.buensaborbp.entity.Promocion;
import com.aluracursos.buensaborbp.repository.ArticuloRepository;
import com.aluracursos.buensaborbp.repository.PromocionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Desactivar / Activar un producto o un insumo desde el admin (baja lógica). Un artículo inactivo
// deja de salir en el menú, no se puede agregar al carrito y no se ofrece en los buscadores de
// recetas y combos; sigue en el historial de pedidos y en las recetas que ya lo usan.
// Regla elegida por la usuaria: no se puede desactivar algo que está en un combo activo (habría
// que desactivar o cambiar el combo primero), así nunca se vende un combo con algo que ya no se ofrece.
@Service
public class ActivacionArticuloService {

    private final ArticuloRepository articuloRepository;
    private final PromocionRepository promocionRepository;

    public ActivacionArticuloService(ArticuloRepository articuloRepository, PromocionRepository promocionRepository) {
        this.articuloRepository = articuloRepository;
        this.promocionRepository = promocionRepository;
    }

    // tipo: ArticuloManufacturado o ArticuloInsumo, según la pantalla desde la que se pide (un id
    // de insumo no se puede desactivar por la URL de productos ni al revés).
    @Transactional
    public void cambiarActivo(Long id, boolean activo, Class<? extends Articulo> tipo) {
        Articulo articulo = articuloRepository.findById(id)
                .map(a -> (Articulo) Hibernate.unproxy(a))
                .filter(tipo::isInstance)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el artículo con ID: " + id));
        if (Boolean.valueOf(activo).equals(articulo.getActivo())) {
            return;
        }
        if (!activo) {
            List<String> combos = promocionRepository.findQueIncluyenArticulo(id).stream()
                    .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                    .map(Promocion::getNombre)
                    .toList();
            if (!combos.isEmpty()) {
                throw new IllegalStateException("No se puede desactivar \"" + articulo.getNombre().trim()
                        + "\" porque está en " + (combos.size() == 1 ? "el combo activo " : "los combos activos ")
                        + String.join(", ", combos) + ". Desactivá o cambiá " + (combos.size() == 1 ? "ese combo" : "esos combos") + " primero.");
            }
        }
        // Solo el flag activo: esVendible en un insumo significa "se vende directo" (no "para
        // elaborar") y no tiene que cambiar al desactivarlo.
        articulo.setActivo(activo);
        articuloRepository.save(articulo);
    }
}
