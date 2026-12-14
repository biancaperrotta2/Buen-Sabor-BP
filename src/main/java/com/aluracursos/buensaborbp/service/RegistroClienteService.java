package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.ClienteFullResponse;
import com.aluracursos.buensaborbp.dto.RegistroClienteRequest;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.mapper.ClienteMapper;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RegistroClienteService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteMapper clienteMapper;
    private final PasswordEncoder passwordEncoder;
    private final FirebaseUserMirrorService firebaseUserMirrorService;

    // Método para registrar cliente
    @Transactional
    public ClienteFullResponse registrar(RegistroClienteRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.findByEmail(email).isPresent()) {
            throw new IllegalStateException("Ya existe una cuenta con ese email. Probá iniciar sesión.");
        }
        String[] partes = request.nombreCompleto().trim().replaceAll("\\s+", " ").split(" ", 2);
        Cliente cliente = Cliente.builder()
                .nombre(partes[0])
                .apellido(partes.length > 1 ? partes[1] : "")
                .usuario(generarNombreDeUsuario(email))
                .email(email)
                .telefono(request.telefono().trim())
                .password(passwordEncoder.encode(request.password()))
                .rol(Rol.CLIENTE)
                .activo(true)
                .build();
        cliente.setFirebaseUid(firebaseUserMirrorService.crearEspejo(
                email, request.password(), cliente.getNombre() + " " + cliente.getApellido()));
        return clienteMapper.toFullResponse(usuarioRepository.save(cliente));
    }

    String generarNombreDeUsuario(String email) {
        String base = email.substring(0, email.indexOf('@'));
        String candidato = base;
        int sufijo = 1;
        while (usuarioRepository.findByUsuario(candidato).isPresent()) {
            candidato = base + (sufijo++);
        }
        return candidato;
    }
}
