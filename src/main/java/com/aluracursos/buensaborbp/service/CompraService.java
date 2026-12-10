package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.CompraDtos.CompraRequest;
import com.aluracursos.buensaborbp.dto.CompraDtos.CompraResponse;
import com.aluracursos.buensaborbp.dto.CompraDtos.ItemRequest;
import com.aluracursos.buensaborbp.dto.CompraDtos.ItemResponse;
import com.aluracursos.buensaborbp.dto.ExistenciaInsumoRequest;
import com.aluracursos.buensaborbp.entity.ArticuloInsumo;
import com.aluracursos.buensaborbp.entity.Compra;
import com.aluracursos.buensaborbp.entity.ExistenciaInsumo;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.repository.CompraRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Compras a proveedores con varios insumos. Cada renglón se carga como una existencia normal
// (ExistenciaInsumoService: suma stock y actualiza costos); si un renglón falla, no se guarda
// nada de la compra (todo va en una sola transacción).
@Service
public class CompraService {

    private final CompraRepository compraRepository;
    private final ExistenciaInsumoService existenciaService;

    public CompraService(CompraRepository compraRepository, ExistenciaInsumoService existenciaService) {
        this.compraRepository = compraRepository;
        this.existenciaService = existenciaService;
    }

    @Transactional(readOnly = true)
    public List<CompraResponse> listar() {
        return compraRepository.findAllByOrderByFechaDescIdDesc().stream().map(this::aResponse).toList();
    }

    @Transactional(readOnly = true)
    public CompraResponse obtener(Long id) {
        return aResponse(buscar(id));
    }

    @Transactional
    public CompraResponse registrar(CompraRequest request) {
        LocalDate fecha = request.fecha() != null ? request.fecha() : LocalDate.now();
        Set<Long> vistos = new HashSet<>();
        for (ItemRequest item : request.items()) {
            if (!vistos.add(item.insumoId())) {
                throw new IllegalArgumentException("Hay un insumo repetido en la compra: juntá las cantidades en un solo renglón");
            }
        }

        Compra compra = compraRepository.save(Compra.builder()
                .fecha(fecha)
                .proveedor(limpiar(request.proveedor()))
                .observaciones(limpiar(request.observaciones()))
                .fechaRegistro(LocalDateTime.now())
                .registradaPor(usuarioActual())
                .build());

        for (ItemRequest item : request.items()) {
            ExistenciaInsumo existencia = existenciaService.crearParaCompra(item.insumoId(),
                    new ExistenciaInsumoRequest(fecha, item.cantidad(), item.costoUnitario(), item.fechaVencimiento()), compra);
            compra.getItems().add(existencia);
        }
        return aResponse(compra);
    }

    private CompraResponse aResponse(Compra c) {
        List<ItemResponse> items = c.getItems().stream().map(e -> {
            ArticuloInsumo insumo = e.getInsumo();
            BigDecimal costoTotal = e.getCostoUnitario().multiply(BigDecimal.valueOf(e.getCantidad())).setScale(2, RoundingMode.HALF_UP);
            return new ItemResponse(e.getId(), insumo.getId(), insumo.getNombre(),
                    insumo.getUnidadMedidaEnum() != null ? insumo.getUnidadMedidaEnum().getAbreviatura() : null,
                    insumo.convertirDesdeCantidadBase(e.getCantidad()), e.getCostoUnitario(), costoTotal, e.getFechaVencimiento());
        }).toList();
        BigDecimal total = items.stream().map(ItemResponse::costoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CompraResponse(c.getId(), c.getFecha(), c.getProveedor(), c.getObservaciones(), c.getFechaRegistro(),
                c.getRegistradaPor(), total, items);
    }

    private Compra buscar(Long id) {
        return compraRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("No se encontró la compra con ID: " + id));
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static String usuarioActual() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Usuario u) {
            return ((u.getNombre() != null ? u.getNombre() : "") + " " + (u.getApellido() != null ? u.getApellido() : "")).trim();
        }
        return null;
    }
}
