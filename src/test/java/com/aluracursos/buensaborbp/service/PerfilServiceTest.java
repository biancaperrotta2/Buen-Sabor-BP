package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.PerfilDtos.ContrasenaRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.DatosRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.EliminarCuentaRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.EmailRequest;
import com.aluracursos.buensaborbp.dto.PerfilDtos.PerfilResponse;
import com.aluracursos.buensaborbp.dto.PerfilDtos.TelefonoRequest;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.Empleado;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import com.aluracursos.buensaborbp.exception.ContrasenaIncorrectaException;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.repository.PedidoRepository;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

// "Mi perfil": datos del cliente, teléfono del empleado, email y contraseña con la contraseña
// actual (o un idToken de Firebase si la reseteó por ahí), y la cuenta espejo de Firebase al día.
@ExtendWith(MockitoExtension.class)
class PerfilServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private FirebaseUserMirrorService firebase;
    @Mock private PedidoRepository pedidoRepository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private PerfilService service;
    private Cliente cliente;
    private Empleado cajero;

    @BeforeEach
    void setUp() {
        service = new PerfilService(usuarioRepository, encoder, firebase, pedidoRepository);
        cliente = new Cliente();
        cliente.setId_usuario(10L);
        cliente.setNombre("Ana");
        cliente.setApellido("Pérez");
        cliente.setEmail("ana@mail.com");
        cliente.setTelefono("2615550000");
        cliente.setRol(Rol.CLIENTE);
        cliente.setPassword(encoder.encode("vieja123"));
        cliente.setFirebaseUid("uid-ana");

        cajero = new Empleado();
        cajero.setId_usuario(20L);
        cajero.setNombre("Carlos");
        cajero.setApellido("Caja");
        cajero.setEmail("caja@buensabor.com");
        cajero.setRol(Rol.CAJERO);
        cajero.setPassword(encoder.encode("caja123"));

        lenient().when(usuarioRepository.findById(10L)).thenReturn(Optional.of(cliente));
        lenient().when(usuarioRepository.findById(20L)).thenReturn(Optional.of(cajero));
        lenient().when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("El perfil dice si es cliente y si entra con Google")
    void obtener() {
        PerfilResponse r = service.obtener(10L);
        assertThat(r.esCliente()).isTrue();
        assertThat(r.cuentaGoogle()).isFalse();
        assertThat(service.obtener(20L).esCliente()).isFalse();
    }

    @Test
    @DisplayName("El cliente edita nombre, apellido y teléfono sin contraseña")
    void actualizarDatos_cliente() {
        PerfilResponse r = service.actualizarDatos(10L, new DatosRequest(" Ana María ", "Gómez", "+54 9 261 5551111"));
        assertThat(r.nombre()).isEqualTo("Ana María");
        assertThat(r.apellido()).isEqualTo("Gómez");
        assertThat(r.telefono()).isEqualTo("+54 9 261 5551111");
    }

    @Test
    @DisplayName("Un empleado no puede cambiar su nombre desde Mi perfil")
    void actualizarDatos_empleado_rechaza() {
        assertThrows(AccessDeniedException.class, () -> service.actualizarDatos(20L, new DatosRequest("X", "Y", "2615550000")));
    }

    @Test
    @DisplayName("El empleado cambia el teléfono con su contraseña; con una incorrecta, no")
    void cambiarTelefono() {
        assertThat(service.cambiarTelefono(20L, new TelefonoRequest("2614440000", "caja123", null)).telefono())
                .isEqualTo("2614440000");
        assertThrows(ContrasenaIncorrectaException.class,
                () -> service.cambiarTelefono(20L, new TelefonoRequest("111111111", "mal", null)));
        assertThat(cajero.getTelefono()).isEqualTo("2614440000");
    }

    @Test
    @DisplayName("Cambiar el email actualiza Firebase primero y después la base")
    void cambiarEmail_ok() {
        when(usuarioRepository.findByEmail("nueva@mail.com")).thenReturn(Optional.empty());
        PerfilResponse r = service.cambiarEmail(10L, new EmailRequest("Nueva@Mail.com", "vieja123", null));

        assertThat(r.email()).isEqualTo("nueva@mail.com");
        verify(firebase).actualizarEmail("uid-ana", "nueva@mail.com");
    }

    @Test
    @DisplayName("Si Firebase rechaza el email, no se cambia en la base")
    void cambiarEmail_firebaseFalla() {
        when(usuarioRepository.findByEmail("nueva@mail.com")).thenReturn(Optional.empty());
        doThrow(new IllegalStateException("Ese email ya está en uso por otra cuenta"))
                .when(firebase).actualizarEmail(anyString(), anyString());

        assertThrows(IllegalStateException.class,
                () -> service.cambiarEmail(10L, new EmailRequest("nueva@mail.com", "vieja123", null)));
        assertThat(cliente.getEmail()).isEqualTo("ana@mail.com");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("No se puede usar un email de otra cuenta ni confirmar con contraseña incorrecta")
    void cambiarEmail_rechazos() {
        when(usuarioRepository.findByEmail("caja@buensabor.com")).thenReturn(Optional.of(cajero));
        assertThrows(IllegalStateException.class,
                () -> service.cambiarEmail(10L, new EmailRequest("caja@buensabor.com", "vieja123", null)));
        assertThrows(ContrasenaIncorrectaException.class,
                () -> service.cambiarEmail(10L, new EmailRequest("otra@mail.com", "mal", null)));
        verifyNoInteractions(firebase);
    }

    @Test
    @DisplayName("Una cuenta de Google no cambia email ni contraseña")
    void cuentaGoogle() {
        cliente.setOauth2Id("google-123");
        assertThrows(IllegalStateException.class,
                () -> service.cambiarEmail(10L, new EmailRequest("otra@mail.com", "vieja123", null)));
        assertThrows(IllegalStateException.class,
                () -> service.cambiarContrasena(10L, new ContrasenaRequest("vieja123", "nueva123", "nueva123", null)));
    }

    @Test
    @DisplayName("Cambiar la contraseña la guarda encriptada y actualiza la cuenta espejo")
    void cambiarContrasena_ok() {
        service.cambiarContrasena(10L, new ContrasenaRequest("vieja123", "nueva456", "nueva456", null));

        assertThat(encoder.matches("nueva456", cliente.getPassword())).isTrue();
        verify(firebase).actualizarContrasena("uid-ana", "nueva456");
    }

    @Test
    @DisplayName("Confirmación distinta, misma contraseña o actual incorrecta se rechazan")
    void cambiarContrasena_rechazos() {
        assertThrows(IllegalArgumentException.class,
                () -> service.cambiarContrasena(10L, new ContrasenaRequest("vieja123", "nueva456", "otra", null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.cambiarContrasena(10L, new ContrasenaRequest("vieja123", "vieja123", "vieja123", null)));
        assertThrows(ContrasenaIncorrectaException.class,
                () -> service.cambiarContrasena(10L, new ContrasenaRequest("mal", "nueva456", "nueva456", null)));
        assertThat(encoder.matches("vieja123", cliente.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Quien reseteó la contraseña con Firebase confirma con un idToken de su propia cuenta")
    void contrasenaReseteadaEnFirebase() {
        when(firebase.uidDeToken("token-ana")).thenReturn("uid-ana");
        when(firebase.uidDeToken("token-otro")).thenReturn("uid-otro");

        assertThrows(ContrasenaIncorrectaException.class,
                () -> service.cambiarContrasena(10L, new ContrasenaRequest("deFirebase1", "nueva456", "nueva456", "token-otro")));
        service.cambiarContrasena(10L, new ContrasenaRequest("deFirebase1", "nueva456", "nueva456", "token-ana"));
        assertThat(encoder.matches("nueva456", cliente.getPassword())).isTrue();
    }

    // ---------- Eliminar cuenta ----------

    @Test
    @DisplayName("Eliminar cuenta: un cliente sin pedidos en curso queda desactivado")
    void eliminarCuentaCliente() {
        when(pedidoRepository.clienteTienePedidosEnCurso(eq(10L), any())).thenReturn(false);
        service.eliminarCuenta(10L, new EliminarCuentaRequest("vieja123", null));
        assertThat(cliente.getActivo()).isFalse();
        verify(usuarioRepository).save(cliente);
    }

    @Test
    @DisplayName("Eliminar cuenta: con pedidos en curso no se permite")
    void eliminarCuentaConPedidosEnCurso() {
        when(pedidoRepository.clienteTienePedidosEnCurso(eq(10L), any())).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.eliminarCuenta(10L, new EliminarCuentaRequest("vieja123", null)));
        assertThat(cliente.getActivo()).isNotEqualTo(false);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Eliminar cuenta: contraseña incorrecta no desactiva nada")
    void eliminarCuentaContrasenaIncorrecta() {
        assertThrows(ContrasenaIncorrectaException.class,
                () -> service.eliminarCuenta(10L, new EliminarCuentaRequest("otra", null)));
        assertThat(cliente.getActivo()).isNotEqualTo(false);
    }

    @Test
    @DisplayName("Eliminar cuenta: un empleado (no repartidor) queda desactivado")
    void eliminarCuentaEmpleado() {
        service.eliminarCuenta(20L, new EliminarCuentaRequest("caja123", null));
        assertThat(cajero.getActivo()).isFalse();
    }

    @Test
    @DisplayName("Eliminar cuenta: un repartidor con entregas en camino no puede")
    void eliminarCuentaRepartidorEnCamino() {
        cajero.setRol(Rol.REPARTIDOR);
        when(pedidoRepository.repartidorTieneEntregasEn(eq(20L), any())).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.eliminarCuenta(20L, new EliminarCuentaRequest("caja123", null)));
        assertThat(cajero.getActivo()).isNotEqualTo(false);
    }

    @Test
    @DisplayName("Eliminar cuenta: el administrador no puede")
    void eliminarCuentaAdmin() {
        cajero.setRol(Rol.ADMIN);
        assertThrows(IllegalStateException.class,
                () -> service.eliminarCuenta(20L, new EliminarCuentaRequest("caja123", null)));
        assertThat(cajero.getActivo()).isNotEqualTo(false);
    }
}
