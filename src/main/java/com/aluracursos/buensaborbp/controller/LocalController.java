package com.aluracursos.buensaborbp.controller;

import com.aluracursos.buensaborbp.dto.LocalResponse;
import com.aluracursos.buensaborbp.dto.RankingProductoResponse;
import com.aluracursos.buensaborbp.entity.Articulo;
import com.aluracursos.buensaborbp.entity.ArticuloManufacturado;
import com.aluracursos.buensaborbp.entity.Sucursal;
import com.aluracursos.buensaborbp.repository.ArticuloRepository;
import com.aluracursos.buensaborbp.repository.SucursalRepository;
import com.aluracursos.buensaborbp.service.ReporteService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;

// GET es público (ver SecurityConfig): el local es uno solo (la primera sucursal activa, igual que
// al crear un pedido). Lo usa el carrito para "¿Cómo llegar?" y el aviso de local cerrado.
@RestController
@RequestMapping("/local")
@RequiredArgsConstructor
public class LocalController {

    private final SucursalRepository sucursalRepository;
    private final ReporteService reporteService;
    private final ArticuloRepository articuloRepository;

    public record MasPedidoResponse(Long idArticulo, String nombre) {}

    public record AbiertoManualRequest(@NotNull Boolean abierto) {}

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<LocalResponse> obtener() {
        return ResponseEntity.ok(aRespuesta(local()));
    }

    // Artículo más vendido del último año (pedidos no cancelados) entre los que hoy están a la venta,
    // para la etiqueta "La más pedida" del catálogo. Público como el resto del menú; sin ventas, 204.
    @GetMapping("/mas-pedido")
    @Transactional(readOnly = true)
    public ResponseEntity<MasPedidoResponse> masPedido() {
        LocalDate hoy = LocalDate.now();
        return reporteService.rankingProductos(hoy.minusYears(1), hoy).stream()
                .filter(r -> articuloRepository.findById(r.idArticulo()).map(LocalController::estaEnElMenu).orElse(false))
                .findFirst()
                .map((RankingProductoResponse r) -> ResponseEntity.ok(new MasPedidoResponse(r.idArticulo(), r.nombreArticulo())))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    private static boolean estaEnElMenu(Articulo articulo) {
        Object real = Hibernate.unproxy(articulo);
        if (real instanceof ArticuloManufacturado m && Boolean.TRUE.equals(m.getEsSemielaborado())) {
            return false;
        }
        return Boolean.TRUE.equals(articulo.getActivo()) && !Boolean.FALSE.equals(articulo.getEsVendible());
    }

    // Interruptor del panel de Administración: abre el local fuera de horario (o lo devuelve a
    // su horario normal). Queda guardado hasta que el administrador lo cambie.
    @PutMapping("/abierto-manual")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<LocalResponse> cambiarAbiertoManual(@Valid @RequestBody AbiertoManualRequest request) {
        Sucursal sucursal = local();
        sucursal.setAbiertoManual(request.abierto());
        return ResponseEntity.ok(aRespuesta(sucursalRepository.save(sucursal)));
    }

    private Sucursal local() {
        return sucursalRepository.findByActivoTrue().stream().findFirst()
                .orElseThrow(() -> new EntityNotFoundException("No hay ningún local cargado"));
    }

    private LocalResponse aRespuesta(Sucursal s) {
        return new LocalResponse(s.getNombre(), s.direccionTexto(), s.getHorarioApertura(),
                s.getHorarioCierre(), s.estaAbierta(LocalTime.now()), Boolean.TRUE.equals(s.getAbiertoManual()));
    }
}
