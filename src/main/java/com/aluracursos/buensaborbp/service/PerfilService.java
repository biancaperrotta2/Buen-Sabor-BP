package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.PerfilDtos.ContrasenaRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.DatosRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.EliminarCuentaRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.EmailRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.PerfilResponse;
import com.aluracursos.buensaborbp.dto.PerfilDtos.TelefonoRequest;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.Empleado;
import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.exception.ContrasenaIncorrectaException;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.repository.PedidoRepository;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.Hibernate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// "Mi perfil" del usuario logueado.
// - Cliente (historia #6): edita nombre, apellido y teléfono; email y contraseña con su diálogo.
// - Empleado (historias #31 a #33): solo ve nombre y email; cambia teléfono y contraseña.
// Los cambios de email, teléfono (empleado) y contraseña piden la contraseña actual. La cuenta
// espejo de Firebase (usada por "¿Olvidaste tu contraseña?") se mantiene con el mismo email y clave.
@Service
public class PerfilService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final FirebaseUserMirrorService firebase;
    private final PedidoRepository pedidoRepository;

    public PerfilService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                         FirebaseUserMirrorService firebase, PedidoRepository pedidoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.firebase = firebase;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public PerfilResponse obtener(Long idUsuario) {
        return aResponse(buscar(idUsuario));
    }

    @Transactional
    public PerfilResponse actualizarDatos(Long idUsuario, DatosRequest request) {
        Usuario usuario = buscar(idUsuario);
        if (!esCliente(usuario)) {
            throw new AccessDeniedException("Solo un cliente puede editar su nombre desde Mi perfil");
        }
        usuario.setNombre(request.nombre().trim());
        usuario.setApellido(request.apellido().trim());
        usuario.setTelefono(request.telefono().trim());
        return aResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public PerfilResponse cambiarTelefono(Long idUsuario, TelefonoRequest request) {
        Usuario usuario = buscar(idUsuario);
        verificarContrasena(usuario, request.contrasenaActual(), request.firebaseIdToken());
        usuario.setTelefono(request.telefono().trim());
        return aResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public PerfilResponse cambiarEmail(Long idUsuario, EmailRequest request) {
        Usuario usuario = buscar(idUsuario);
        if (!esCliente(usuario)) {
            throw new AccessDeniedException("El email de un empleado lo cambia el administrador");
        }
        exigirCuentaPropia(usuario);
        String nuevo = request.nuevoEmail().trim().toLowerCase();
        if (nuevo.equalsIgnoreCase(usuario.getEmail())) {
            throw new IllegalArgumentException("Ese ya es tu email actual");
        }
        verificarContrasena(usuario, request.contrasena(), request.firebaseIdToken());
        usuarioRepository.findByEmail(nuevo)
                .filter(otro -> !otro.getId_usuario().equals(usuario.getId_usuario()))
                .ifPresent(otro -> {
                    throw new IllegalStateException("Ese email ya está en uso por otra cuenta");
                });
        // Primero Firebase: si lo rechaza, no se cambia nada (la recuperación de contraseña
        // quedaría apuntando a otro email).
        if (usuario.getFirebaseUid() != null) {
            firebase.actualizarEmail(usuario.getFirebaseUid(), nuevo);
        }
        usuario.setEmail(nuevo);
        return aResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public void cambiarContrasena(Long idUsuario, ContrasenaRequest request) {
        Usuario usuario = buscar(idUsuario);
        exigirCuentaPropia(usuario);
        if (!request.nuevaContrasena().equals(request.confirmacion())) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña");
        }
        if (request.nuevaContrasena().equals(request.contrasenaActual())) {
            throw new IllegalArgumentException("La nueva contraseña tiene que ser distinta de la actual");
        }
        verificarContrasena(usuario, request.contrasenaActual(), request.firebaseIdToken());
        usuario.setPassword(passwordEncoder.encode(request.nuevaContrasena()));
        usuarioRepository.save(usuario);
        if (usuario.getFirebaseUid() != null) {
            firebase.actualizarContrasena(usuario.getFirebaseUid(), request.nuevaContrasena());
        }
    }

    // "Eliminar cuenta" (cualquier cuenta menos el administrador): es una baja lógica, igual que
    // "Desactivar" en Clientes/Empleados. Los pedidos y facturas se conservan y el administrador
    // puede reactivarla. No se permite con pedidos en curso (cliente) o entregas en camino (repartidor).
    @Transactional
    public void eliminarCuenta(Long idUsuario, EliminarCuentaRequest request) {
        Usuario usuario = (Usuario) Hibernate.unproxy(buscar(idUsuario));
        if (usuario.getRol() == Rol.ADMIN) {
            throw new IllegalStateException("La cuenta del administrador no se puede eliminar");
        }
        if (!esCuentaGoogle(usuario)) {
            verificarContrasena(usuario, request.contrasenaActual(), request.firebaseIdToken());
        }
        if (usuario instanceof Cliente c) {
            if (pedidoRepository.clienteTienePedidosEnCurso(idUsuario, List.of(Estado.ENTREGADO, Estado.CANCELADO))) {
                throw new IllegalStateException("Tenés pedidos en curso. Podés eliminar tu cuenta cuando se entreguen o se cancelen.");
            }
            c.setActivo(false);
        } else if (usuario instanceof Empleado e) {
            if (e.getRol() == Rol.REPARTIDOR && pedidoRepository.repartidorTieneEntregasEn(idUsuario, Estado.EN_CAMINO)) {
                throw new IllegalStateException("Tenés entregas en camino. Podés eliminar tu cuenta cuando las termines.");
            }
            e.setActivo(false);
        }
        usuarioRepository.save(usuario);
    }

    // ---------- auxiliares ----------

    // Vale la contraseña de nuestra base o, para quien la reseteó con Firebase, un idToken de
    // Firebase del mismo usuario (el frontend lo consigue iniciando sesión ahí con lo que escribió).
    private void verificarContrasena(Usuario usuario, String contrasena, String firebaseIdToken) {
        if (contrasena != null && passwordEncoder.matches(contrasena, usuario.getPassword())) {
            return;
        }
        if (firebaseIdToken != null && !firebaseIdToken.isBlank() && usuario.getFirebaseUid() != null
                && usuario.getFirebaseUid().equals(firebase.uidDeToken(firebaseIdToken))) {
            return;
        }
        throw new ContrasenaIncorrectaException();
    }

    // Una cuenta creada con "Continuar con Google" no tiene contraseña propia (se generó una al
    // azar) ni cuenta espejo en Firebase: email y contraseña los maneja Google.
    private void exigirCuentaPropia(Usuario usuario) {
        if (esCuentaGoogle(usuario)) {
            throw new IllegalStateException("Tu cuenta ingresa con Google: el email y la contraseña se administran desde Google");
        }
    }

    private static boolean esCuentaGoogle(Usuario usuario) {
        return usuario.getOauth2Id() != null && !usuario.getOauth2Id().isBlank();
    }

    private static boolean esCliente(Usuario usuario) {
        return Hibernate.unproxy(usuario) instanceof Cliente;
    }

    private Usuario buscar(Long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró tu usuario"));
    }

    private static PerfilResponse aResponse(Usuario u) {
        return new PerfilResponse(u.getId_usuario(), u.getNombre(), u.getApellido(), u.getEmail(), u.getTelefono(),
                u.getRol() != null ? u.getRol().name() : null, esCliente(u), esCuentaGoogle(u),
                u.getFirebaseUid() != null && !u.getFirebaseUid().isBlank());
    }
}
