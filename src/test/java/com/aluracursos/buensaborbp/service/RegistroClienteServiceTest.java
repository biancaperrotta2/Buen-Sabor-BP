package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.RegistroClienteRequest;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.mapper.ClienteMapper;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistroClienteServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ClienteMapper clienteMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private FirebaseUserMirrorService firebase;

    private RegistroClienteService service;

    @BeforeEach
    void setUp() {
        service = new RegistroClienteService(usuarioRepository, clienteMapper, passwordEncoder, firebase);
    }

    private Cliente registrar(String nombreCompleto, String email) {
        when(usuarioRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secreta1")).thenReturn("hash");
        when(firebase.crearEspejo(anyString(), anyString(), anyString())).thenReturn("uid-1");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        service.registrar(new RegistroClienteRequest(nombreCompleto, "+54 261 4234234", email, "secreta1"));
        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        return (Cliente) guardado.getValue();
    }

    @Test
    void separaNombreYApellido_yCompletaElResto() {
        when(usuarioRepository.findByUsuario("ana.perez")).thenReturn(Optional.empty());
        Cliente c = registrar("  Ana María   Pérez Gómez ", "Ana.Perez@Example.com");

        assertThat(c.getNombre()).isEqualTo("Ana");
        assertThat(c.getApellido()).isEqualTo("María Pérez Gómez");
        assertThat(c.getEmail()).isEqualTo("ana.perez@example.com");
        assertThat(c.getUsuario()).isEqualTo("ana.perez");
        assertThat(c.getPassword()).isEqualTo("hash");
        assertThat(c.getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(c.getFechaNacimiento()).isNull();
        assertThat(c.getFirebaseUid()).isEqualTo("uid-1");
        verify(firebase).crearEspejo("ana.perez@example.com", "secreta1", c.getNombre() + " " + c.getApellido());
    }

    @Test
    void usuarioRepetido_agregaUnNumero() {
        when(usuarioRepository.findByUsuario("juan")).thenReturn(Optional.of(new Cliente()));
        when(usuarioRepository.findByUsuario("juan1")).thenReturn(Optional.of(new Cliente()));
        when(usuarioRepository.findByUsuario("juan2")).thenReturn(Optional.empty());

        assertThat(registrar("Juan Gómez", "juan@example.com").getUsuario()).isEqualTo("juan2");
    }

    @Test
    void emailYaRegistrado_rechazaSinCrearNada() {
        when(usuarioRepository.findByEmail("juan@example.com")).thenReturn(Optional.of(new Cliente()));

        assertThatThrownBy(() -> service.registrar(
                new RegistroClienteRequest("Juan Gómez", "2614234234", "Juan@example.com", "secreta1")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Ya existe una cuenta con ese email");
        verifyNoInteractions(firebase);
        verify(usuarioRepository, never()).save(any());
    }
}
