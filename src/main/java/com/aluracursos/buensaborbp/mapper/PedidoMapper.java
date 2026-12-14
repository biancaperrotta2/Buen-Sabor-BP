package com.aluracursos.buensaborbp.mapper;

import com.aluracursos.buensaborbp.dto.ItemCocinaResponse;
import com.aluracursos.buensaborbp.dto.PedidoBaseResponse;
import com.aluracursos.buensaborbp.dto.PedidoCajaResponse;
import com.aluracursos.buensaborbp.dto.PedidoCocinaResponse;
import com.aluracursos.buensaborbp.dto.PedidoEntregaResponse;
import com.aluracursos.buensaborbp.dto.PedidoFullResponse;
import com.aluracursos.buensaborbp.entity.Articulo;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturado;
import com.aluracursos.buensaborbp.entity.DetallePedido;
import com.aluracursos.buensaborbp.entity.Pedido;
import com.aluracursos.buensaborbp.entity.Promocion;
import org.hibernate.Hibernate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = {DetallePedidoMapper.class})
public interface PedidoMapper {
    @Mapping(target = "estadoPedido", source = "estado")
    @Mapping(target = "detalles", source = "detallePedidos")
    @Mapping(target = "idFactura", source = "factura.id")
    PedidoBaseResponse toBaseResponse(Pedido pedido);

    List<PedidoBaseResponse> toBaseResponseList(List<Pedido> pedidos);

    @Mapping(target = "estadoPedido", source = "estado")
    @Mapping(target = "cliente", expression = "java(pedido.getCliente() == null ? null : new com.aluracursos.buensaborbp.dto.ClienteBaseResponse(pedido.getCliente().getId_usuario(), pedido.getCliente().getNombre(), pedido.getCliente().getApellido(), null, pedido.getCliente().getEmail(), pedido.getCliente().getTelefono(), null, null))")
    @Mapping(target = "items", source = "detallePedidos")
    PedidoCocinaResponse toCocinaResponse(Pedido pedido);

    List<PedidoCocinaResponse> toCocinaResponseList(List<Pedido> pedidos);

    List<ItemCocinaResponse> toItemsCocina(List<DetallePedido> detalles);

    default ItemCocinaResponse toItemCocina(DetallePedido detalle) {
        return itemCocina(detalle.getArticulo(), detalle.getCantidad());
    }

    private static ItemCocinaResponse itemCocina(Articulo articuloLazy, int cantidad) {
        Articulo articulo = (Articulo) Hibernate.unproxy(articuloLazy);
        if (articulo instanceof Promocion promocion) {
            List<ItemCocinaResponse> incluye = promocion.getPromocionDetalle().stream()
                .filter(d -> d.getArticulos() != null)
                .map(d -> itemCocina(d.getArticulos(), d.getCantidad() * cantidad))
                .toList();
            String imagen = promocion.getImagenesPromocion() == null || promocion.getImagenesPromocion().isEmpty()
                ? null : promocion.getImagenesPromocion().get(0).getUrlImagen();
            return new ItemCocinaResponse(promocion.getNombre(), cantidad, imagen, null, incluye);
        }
        String preparacion = articulo instanceof ArticuloManufacturado manufacturado
            && manufacturado.getPreparacion() != null && !manufacturado.getPreparacion().isBlank()
                ? manufacturado.getPreparacion() : null;
        String imagen = articulo.getImagenes() == null || articulo.getImagenes().isEmpty()
            ? null : articulo.getImagenes().get(0).getUrlImagen();
        return new ItemCocinaResponse(articulo.getNombre(), cantidad, imagen, preparacion, List.of());
    }

    @Mapping(target = "estadoPedido", source = "estado")
    @Mapping(target = "cliente", expression = "java(pedido.getCliente() == null ? null : new com.aluracursos.buensaborbp.dto.ClienteBaseResponse(pedido.getCliente().getId_usuario(), pedido.getCliente().getNombre(), pedido.getCliente().getApellido(), null, pedido.getCliente().getEmail(), pedido.getCliente().getTelefono(), null, null))")
    @Mapping(target = "repartidor", expression = "java(pedido.getRepartidor() == null ? null : new com.aluracursos.buensaborbp.dto.RepartidorResponse(pedido.getRepartidor().getId_usuario(), pedido.getRepartidor().getNombre(), pedido.getRepartidor().getApellido()))")
    PedidoFullResponse toFullResponse(Pedido pedido);

    @Mapping(target = "estadoPedido", source = "estado")
    @Mapping(target = "nombreCliente", expression = "java(pedido.getCliente() == null ? null : (pedido.getCliente().getNombre() + \" \" + pedido.getCliente().getApellido()).trim())")
    @Mapping(target = "telefonoCliente", source = "cliente.telefono")
    @Mapping(target = "latitud", source = "latitudEntrega")
    @Mapping(target = "longitud", source = "longitudEntrega")
    @Mapping(target = "items", source = "detallePedidos")
    PedidoEntregaResponse toEntregaResponse(Pedido pedido);

    List<PedidoEntregaResponse> toEntregaResponseList(List<Pedido> pedidos);

    @Mapping(target = "estadoPedido", source = "estado")
    @Mapping(target = "cliente", expression = "java(pedido.getCliente() == null ? null : new com.aluracursos.buensaborbp.dto.ClienteBaseResponse(pedido.getCliente().getId_usuario(), pedido.getCliente().getNombre(), pedido.getCliente().getApellido(), null, pedido.getCliente().getEmail(), pedido.getCliente().getTelefono(), null, null))")
    PedidoCajaResponse toCajaResponse(Pedido pedido);

    List<PedidoCajaResponse> toCajaResponseList(List<Pedido> pedidos);
}
