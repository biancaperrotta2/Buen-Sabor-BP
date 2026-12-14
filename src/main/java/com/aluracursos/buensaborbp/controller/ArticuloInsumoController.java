package com.aluracursos.buensaborbp.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.aluracursos.buensaborbp.dto.ArticuloInsumoBaseResponse;
import com.aluracursos.buensaborbp.dto.ArticuloInsumoFullResponse;
import com.aluracursos.buensaborbp.dto.ArticuloInsumoRequest;
import com.aluracursos.buensaborbp.dto.ExistenciaInsumoRequest;
import com.aluracursos.buensaborbp.dto.ExistenciaInsumoResponse;
import com.aluracursos.buensaborbp.service.ExistenciaInsumoService;
import com.aluracursos.buensaborbp.dto.PageResponse;
import com.aluracursos.buensaborbp.dto.UsoInsumoResponse;
import com.aluracursos.buensaborbp.dto.InsumoMenuResponse;
import com.aluracursos.buensaborbp.service.ArticuloInsumoServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/insumos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ArticuloInsumoController {

    private final ArticuloInsumoServiceImpl servicio;
    private final ExistenciaInsumoService existenciaService;
    private final com.aluracursos.buensaborbp.service.ActivacionArticuloService activacionService;

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<PageResponse<ArticuloInsumoBaseResponse>> listarInsumos(
            @RequestParam(required = false, defaultValue = "") String busqueda,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(servicio.getAll(busqueda, pageable));
    }

    @GetMapping("/activos")
    public ResponseEntity<List<ArticuloInsumoBaseResponse>> listarActivos() {
        List<ArticuloInsumoBaseResponse> activos = servicio.getActivos();
        return ResponseEntity.ok(activos);
    }

    @GetMapping("/vendibles")
    @PreAuthorize("permitAll()")
    public ResponseEntity<List<InsumoMenuResponse>> listarVendibles() {
        return ResponseEntity.ok(servicio.getVendibles());
    }

    @GetMapping("/{id}/uso")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<UsoInsumoResponse> obtenerUso(@PathVariable Long id) {
        return ResponseEntity.ok(servicio.obtenerUso(id));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<ArticuloInsumoFullResponse> obtenerPorId(@PathVariable Long id) {
        ArticuloInsumoFullResponse response = servicio.getById(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<ArticuloInsumoFullResponse> crearInsumo(@Valid @RequestBody ArticuloInsumoRequest request) {
        ArticuloInsumoFullResponse creado = servicio.crearArticuloInsumo(request);
        return ResponseEntity.ok(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<ArticuloInsumoFullResponse> actualizarInsumo(
            @PathVariable Long id,
            @Valid @RequestBody ArticuloInsumoRequest request) {

        ArticuloInsumoFullResponse actualizado = servicio.update(id, request);
        return ResponseEntity.ok(actualizado);
    }

    @org.springframework.web.bind.annotation.PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        activacionService.cambiarActivo(id, false, com.aluracursos.buensaborbp.entity.ArticuloInsumo.class);
        return ResponseEntity.noContent().build();
    }

    @org.springframework.web.bind.annotation.PatchMapping("/{id}/activar")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        activacionService.cambiarActivo(id, true, com.aluracursos.buensaborbp.entity.ArticuloInsumo.class);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarInsumo(@PathVariable Long id) {
        servicio.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/existencias")
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public ResponseEntity<List<ExistenciaInsumoResponse>> listarExistencias(@PathVariable Long id) {
        return ResponseEntity.ok(existenciaService.listar(id));
    }

    @PostMapping("/{id}/existencias")
    public ResponseEntity<ExistenciaInsumoResponse> crearExistencia(
            @PathVariable Long id, @Valid @RequestBody ExistenciaInsumoRequest request) {
        return ResponseEntity.ok(existenciaService.crear(id, request));
    }

    @PutMapping("/existencias/{existenciaId}")
    public ResponseEntity<ExistenciaInsumoResponse> editarExistencia(
            @PathVariable Long existenciaId, @Valid @RequestBody ExistenciaInsumoRequest request) {
        return ResponseEntity.ok(existenciaService.editar(existenciaId, request));
    }

    @DeleteMapping("/existencias/{existenciaId}")
    public ResponseEntity<Void> eliminarExistencia(@PathVariable Long existenciaId) {
        existenciaService.eliminar(existenciaId);
        return ResponseEntity.noContent().build();
    }
}
