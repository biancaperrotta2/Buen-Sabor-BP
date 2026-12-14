package com.aluracursos.buensaborbp.controller;

import com.aluracursos.buensaborbp.dto.VerificacionPagoResponse;
import com.aluracursos.buensaborbp.dto.CambiarEstadoPedidoRequest;
import com.aluracursos.buensaborbp.dto.PedidoBaseResponse;
import com.aluracursos.buensaborbp.dto.PedidoCajaResponse;
import com.aluracursos.buensaborbp.dto.PedidoCocinaResponse;
import com.aluracursos.buensaborbp.dto.PedidoEntregaResponse;
import com.aluracursos.buensaborbp.dto.PedidoFullResponse;
import com.aluracursos.buensaborbp.dto.PedidoRequest;
import com.aluracursos.buensaborbp.dto.PreferenciaPagoResponse;
import com.aluracursos.buensaborbp.dto.PagoCriptoResponse;
import com.aluracursos.buensaborbp.dto.RechazoPedidoRequest;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    @PostMapping
    public ResponseEntity<PedidoFullResponse> crear(@Valid @RequestBody PedidoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.crearPedido(request));
    }

    @GetMapping("/mios")
    public ResponseEntity<List<PedidoBaseResponse>> misPedidos(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(pedidoService.historialCliente(usuario.getId_usuario()));
    }

    @GetMapping("/cliente/{clienteId}")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<List<PedidoBaseResponse>> historialDeCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(pedidoService.historialCliente(clienteId));
    }

    @GetMapping("/cocina")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<List<PedidoCocinaResponse>> paraCocina() {
        return ResponseEntity.ok(pedidoService.listarParaCocina());
    }

    @GetMapping("/gestion")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<com.aluracursos.buensaborbp.dto.PageResponse<com.aluracursos.buensaborbp.dto.PedidoTablaResponse>> ordenes(
            @RequestParam(required = false) com.aluracursos.buensaborbp.entity.Enums.Estado estado,
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @org.springframework.data.web.PageableDefault(size = 10, sort = {"fechaPedido", "id"},
                    direction = org.springframework.data.domain.Sort.Direction.DESC) org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(pedidoService.listarOrdenes(estado, busqueda, pageable));
    }

    @GetMapping("/cocina/tabla")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<com.aluracursos.buensaborbp.dto.PageResponse<com.aluracursos.buensaborbp.dto.PedidoTablaResponse>> cocinaTabla(
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @org.springframework.data.web.PageableDefault(size = 10, sort = {"fechaPedido", "id"},
                    direction = org.springframework.data.domain.Sort.Direction.DESC) org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(pedidoService.listarCocinaTabla(busqueda, pageable));
    }

    @GetMapping("/{id}/gestion")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO','COCINERO')")
    public ResponseEntity<com.aluracursos.buensaborbp.dto.PedidoGestionResponse> gestion(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.obtenerGestion(id));
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<List<PedidoCajaResponse>> pendientes() {
        return ResponseEntity.ok(pedidoService.listarPendientes());
    }

    @GetMapping("/para-entregar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<List<PedidoCajaResponse>> paraEntregarEnLocal() {
        return ResponseEntity.ok(pedidoService.listarParaEntregarEnLocal());
    }

    @GetMapping("/reintegros-pendientes")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<List<PedidoCajaResponse>> reintegrosPendientes() {
        return ResponseEntity.ok(pedidoService.listarReintegrosPendientes());
    }

    @PatchMapping("/{id}/reintegro-manual")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<PedidoFullResponse> marcarReintegrado(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.marcarReintegrado(id));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO','COCINERO','REPARTIDOR') or @pedidoSecurity.esDelCliente(authentication, #id)")
    public ResponseEntity<PedidoFullResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.buscarPedidoPorId(id));
    }

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO','COCINERO')")
    public ResponseEntity<PedidoFullResponse> cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoPedidoRequest request) {
        return ResponseEntity.ok(pedidoService.cambiarEstado(id, request.nuevoEstado()));
    }

    @PatchMapping("/{id}/rechazar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<PedidoFullResponse> rechazar(@PathVariable Long id, @Valid @RequestBody RechazoPedidoRequest request) {
        return ResponseEntity.ok(pedidoService.rechazar(id, request.motivo(), request.reintegroManual()));
    }

    @PatchMapping("/{id}/aviso-cancelacion/visto")
    @PreAuthorize("@pedidoSecurity.esDelCliente(authentication, #id)")
    public ResponseEntity<Void> marcarAvisoCancelacionVisto(@PathVariable Long id) {
        pedidoService.marcarAvisoCancelacionVisto(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/pago/preferencia")
    @PreAuthorize("hasRole('ADMIN') or @pedidoSecurity.esDelCliente(authentication, #id)")
    public ResponseEntity<PreferenciaPagoResponse> crearPreferenciaPago(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.crearPreferenciaPago(id));
    }

    @PostMapping("/estimacion")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.aluracursos.buensaborbp.dto.EstimacionResponse> estimarHora(
            @Valid @RequestBody com.aluracursos.buensaborbp.dto.EstimacionRequest request) {
        return ResponseEntity.ok(pedidoService.estimarHora(request));
    }

    @PostMapping("/{id}/pago/cripto")
    @PreAuthorize("hasRole('ADMIN') or @pedidoSecurity.esDelCliente(authentication, #id)")
    public ResponseEntity<PagoCriptoResponse> crearPagoCripto(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.crearPagoCripto(id));
    }

    @PostMapping("/{id}/pago/verificar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO') or @pedidoSecurity.esDelCliente(authentication, #id)")
    public ResponseEntity<VerificacionPagoResponse> verificarPago(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.verificarPago(id));
    }

    @GetMapping("/disponibles-envio")
    @PreAuthorize("hasAnyRole('ADMIN','REPARTIDOR')")
    public ResponseEntity<List<PedidoEntregaResponse>> disponiblesParaEnvio() {
        return ResponseEntity.ok(pedidoService.listarDisponiblesParaEnvio());
    }

    @GetMapping("/mis-entregas")
    @PreAuthorize("hasRole('REPARTIDOR')")
    public ResponseEntity<List<PedidoEntregaResponse>> misEntregas(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(pedidoService.misEntregas(usuario.getId_usuario()));
    }

    @PatchMapping("/{id}/tomar")
    @PreAuthorize("hasRole('REPARTIDOR')")
    public ResponseEntity<PedidoFullResponse> tomarPedido(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(pedidoService.tomarPedido(id, usuario.getId_usuario()));
    }

    @PatchMapping("/{id}/entregar")
    @PreAuthorize("hasRole('ADMIN') or @pedidoSecurity.esDelRepartidor(authentication, #id)")
    public ResponseEntity<PedidoFullResponse> marcarEntregado(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.marcarEntregado(id));
    }

    @PatchMapping("/{id}/pago/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO') or @pedidoSecurity.esDelRepartidor(authentication, #id)")
    public ResponseEntity<PedidoFullResponse> confirmarCobroEfectivo(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.confirmarCobroEfectivo(id));
    }
}
