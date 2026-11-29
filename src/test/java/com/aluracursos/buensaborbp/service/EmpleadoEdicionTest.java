package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.EmpleadoEdicionRequest;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.Empleado;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.mapper.EmpleadoMapper;
import com.aluracursos.buensaborbp.repository.EmpleadoRepository;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// "Editar Empleado" (historia #17): el admin cambia cargo, email y teléfono; no su propio cargo,
// no a Cliente y no con un email de otra cuenta.
@ExtendWith(MockitoExtension.class)
class EmpleadoEdicionTest {

    @Mock private EmpleadoRepository empleadoRepository;
    @Mock private EmpleadoMapper empleadoMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private FirebaseUserMirrorService firebase;

    private EmpleadoServiceImpl service;
    private Empleado cajero;

    @BeforeEach
    void setUp() {
        service = new EmpleadoServiceImpl(empleadoRepository, empleadoMapper, passwordEncoder, usuarioRepository, firebase);
        cajero = new Empleado();
        cajero.setId_usuario(30L);
        cajero.setEmail("cajero@buensabor.com");
        cajero.setTelefono("2617757808");
        cajero.setRol(Rol.CAJERO);
        lenient().when(empleadoRepository.findById(30L)).thenReturn(Optional.of(cajero));
        lenient().when(empleadoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Cambia cargo, email (en minúsculas) y teléfono")
    void actualiza() {
        when(usuarioRepository.findByEmail("nuevo@buensabor.com")).thenReturn(Optional.empty());
        service.actualizarEmpleado(30L, new EmpleadoEdicionRequest(" Nuevo@BuenSabor.com ", "2611112222", Rol.COCINERO), 1L);

        assertThat(cajero.getRol()).isEqualTo(Rol.COCINERO);
        assertThat(cajero.getEmail()).isEqualTo("nuevo@buensabor.com");
        assertThat(cajero.getTelefono()).isEqualTo("2611112222");
        verifyNoInteractions(firebase); // no tiene cuenta espejo
    }

    @Test
    @DisplayName("El admin no puede cambiar su propio cargo (sí su teléfono)")
    void propioCargo() {
        cajero.setRol(Rol.ADMIN);
        when(usuarioRepository.findByEmail(any())).thenReturn(Optional.of(cajero));
        assertThrows(IllegalArgumentException.class,
                () -> service.actualizarEmpleado(30L, new EmpleadoEdicionRequest("cajero@buensabor.com", "2617757808", Rol.CAJERO), 30L));
        assertThat(cajero.getRol()).isEqualTo(Rol.ADMIN);

        service.actualizarEmpleado(30L, new EmpleadoEdicionRequest("cajero@buensabor.com", "2619999999", Rol.ADMIN), 30L);
        assertThat(cajero.getTelefono()).isEqualTo("2619999999");
    }

    @Test
    @DisplayName("No acepta el cargo Cliente ni un email que ya usa otra cuenta")
    void rechazos() {
        assertThrows(IllegalArgumentException.class,
                () -> service.actualizarEmpleado(30L, new EmpleadoEdicionRequest("cajero@buensabor.com", "2617757808", Rol.CLIENTE), 1L));

        Cliente otro = new Cliente();
        otro.setId_usuario(67L);
        when(usuarioRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(otro));
        assertThrows(IllegalStateException.class,
                () -> service.actualizarEmpleado(30L, new EmpleadoEdicionRequest("ana@mail.com", "2617757808", Rol.CAJERO), 1L));
        assertThat(cajero.getEmail()).isEqualTo("cajero@buensabor.com");
        verify(empleadoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Si tiene cuenta espejo en Firebase, el email nuevo se actualiza también ahí")
    void conFirebase() {
        cajero.setFirebaseUid("uid-cajero");
        when(usuarioRepository.findByEmail("nuevo@buensabor.com")).thenReturn(Optional.empty());
        service.actualizarEmpleado(30L, new EmpleadoEdicionRequest("nuevo@buensabor.com", "2617757808", Rol.CAJERO), 1L);

        verify(firebase).actualizarEmail("uid-cajero", "nuevo@buensabor.com");
    }
}
