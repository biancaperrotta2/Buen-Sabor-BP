package com.aluracursos.buensaborbp.infra.security;

import com.aluracursos.buensaborbp.configuracion.FirebaseConfig;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FirebaseLoginService {

    private final UsuarioRepository usuarioRepository;

    public FirebaseLoginService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Usuario autenticar(String idTokenString) {
        FirebaseToken decoded = verificar(idTokenString);

        return usuarioRepository.findByFirebaseUid(decoded.getUid())
                .or(() -> usuarioRepository.findByEmail(decoded.getEmail())
                        .map(usuario -> vincularFirebase(usuario, decoded.getUid())))
                .orElseThrow(() -> new BadCredentialsException(
                        "No existe una cuenta registrada con ese email"));
    }

    private FirebaseToken verificar(String idTokenString) {
        if (!FirebaseConfig.disponible()) {
            throw new BadCredentialsException("El ingreso con Firebase no está configurado en este servidor");
        }
        try {
            return FirebaseAuth.getInstance().verifyIdToken(idTokenString);
        } catch (FirebaseAuthException e) {
            throw new BadCredentialsException("Token de Firebase inválido o vencido", e);
        }
    }

    private Usuario vincularFirebase(Usuario usuario, String firebaseUid) {
        usuario.setFirebaseUid(firebaseUid);
        return usuarioRepository.save(usuario);
    }
}
