package com.aluracursos.buensaborbp.mapper;

import com.aluracursos.buensaborbp.dto.DetalleFacturaResponse;
import com.aluracursos.buensaborbp.entity.DetalleFactura;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DetalleFacturaMapper {
    // Cada línea de factura es o un Articulo o una Promocion (ambos heredan nombre/precioVenta de Articulo)
    @Mapping(target = "subtotal", source = "subTotal")
    @Mapping(target = "nombreArticulo", expression = "java(entity.getArticulo() != null ? entity.getArticulo().getNombre() : (entity.getPromocion() != null ? entity.getPromocion().getNombre() : null))")
    // Precio al que se vendió (subtotal / cantidad), no el precio actual del artículo: si el
    // precio cambia después, la factura tiene que seguir mostrando lo que se cobró.
    @Mapping(target = "precioUnitario", expression = "java(precioVendido(entity))")
    DetalleFacturaResponse toResponse(DetalleFactura entity);

    default java.math.BigDecimal precioVendido(DetalleFactura entity) {
        if (entity.getSubTotal() == null || entity.getCantidad() == null || entity.getCantidad() <= 0) {
            return null;
        }
        return entity.getSubTotal().divide(java.math.BigDecimal.valueOf(entity.getCantidad()), 2, java.math.RoundingMode.HALF_UP);
    }
}
