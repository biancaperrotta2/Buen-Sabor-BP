package com.aluracursos.buensaborbp.controller;

import com.aluracursos.buensaborbp.dto.PerfilDtos;
import com.aluracursos.buensaborbp.dto.PerfilDtos.ContrasenaRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.DatosRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.EmailRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.PerfilResponse;
import com.aluracursos.buensaborbp.dto.PerfilDtos.TelefonoRequest;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.service.PerfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// "Mi perfil" del usuario logueado (cliente o empleado): siempre sobre la propia cuenta, el id
// sale del token y nunca de la URL.
@RestController
@RequestMapping("/perfil")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PerfilController {

    private final PerfilService perfilService;

    @GetMapping
    public ResponseEntity<PerfilResponse> obtener(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(perfilService.obtener(usuario.getId_usuario()));
    }

    @PutMapping
    public ResponseEntity<PerfilResponse> actualizarDatos(@AuthenticationPrincipal Usuario usuario,
                                                          @Valid @RequestBody DatosRequest request) {
        return ResponseEntity.ok(perfilService.actualizarDatos(usuario.getId_usuario(), request));
    }

    @PutMapping("/telefono")
    public ResponseEntity<PerfilResponse> cambiarTelefono(@AuthenticationPrincipal Usuario usuario,
                                                          @Valid @RequestBody TelefonoRequest request) {
        return ResponseEntity.ok(perfilService.cambiarTelefono(usuario.getId_usuario(), request));
    }

    @PutMapping("/email")
    public ResponseEntity<PerfilResponse> cambiarEmail(@AuthenticationPrincipal Usuario usuario,
                                                       @Valid @RequestBody EmailRequest request) {
        return ResponseEntity.ok(perfilService.cambiarEmail(usuario.getId_usuario(), request));
    }

    // Baja lógica de la propia cuenta (no del administrador). Después el token deja de valer.
    @PostMapping("/eliminar")
    public ResponseEntity<Void> eliminarCuenta(@AuthenticationPrincipal Usuario usuario,
                                               @RequestBody PerfilDtos.EliminarCuentaRequest request) {
        perfilService.eliminarCuenta(usuario.getId_usuario(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/contrasena")
    public ResponseEntity<Void> cambiarContrasena(@AuthenticationPrincipal Usuario usuario,
                                                  @Valid @RequestBody ContrasenaRequest request) {
        perfilService.cambiarContrasena(usuario.getId_usuario(), request);
        return ResponseEntity.noContent().build();
    }
}
