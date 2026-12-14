package com.aluracursos.buensaborbp.infra.security;

import com.aluracursos.buensaborbp.configuracion.FirebaseConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FirebaseUserMirrorService {

    private static final Logger log = LoggerFactory.getLogger(FirebaseUserMirrorService.class);

    public String crearEspejo(String email, String password, String nombreCompleto) {
        if (!FirebaseConfig.disponible()) {
            log.info("Firebase desactivado: {} se registra sin cuenta espejo", email);
            return null;
        }
        try {
            UserRecord.CreateRequest request = new UserRecord.CreateRequest()
                    .setEmail(email)
                    .setPassword(password)
                    .setDisplayName(nombreCompleto)
                    .setEmailVerified(false)
                    .setDisabled(false);
            UserRecord userRecord = FirebaseAuth.getInstance().createUser(request);
            return userRecord.getUid();
        } catch (FirebaseAuthException e) {
            log.warn("No se pudo crear el usuario espejo en Firebase para {}: {}", email, e.getMessage());
            return null;
        }
    }

    public void actualizarEmail(String uid, String nuevoEmail) {
        if (!FirebaseConfig.disponible()) {
            log.warn("Firebase desactivado: no se actualiza el email espejo del uid {}", uid);
            return;
        }
        try {
            FirebaseAuth.getInstance().updateUser(new UserRecord.UpdateRequest(uid).setEmail(nuevoEmail));
        } catch (FirebaseAuthException e) {
            log.warn("Firebase rechazó el cambio de email del uid {}: {}", uid, e.getMessage());
            String codigo = e.getAuthErrorCode() != null ? e.getAuthErrorCode().name() : "";
            if (codigo.equals("EMAIL_ALREADY_EXISTS")) {
                throw new IllegalStateException("Ese email ya está en uso por otra cuenta");
            }
            throw new IllegalStateException("No se pudo actualizar el email en este momento. Probá de nuevo más tarde.");
        }
    }

    public void actualizarContrasena(String uid, String nuevaContrasena) {
        if (!FirebaseConfig.disponible()) {
            log.warn("Firebase desactivado: no se actualiza la contraseña espejo del uid {}", uid);
            return;
        }
        try {
            FirebaseAuth.getInstance().updateUser(new UserRecord.UpdateRequest(uid).setPassword(nuevaContrasena));
        } catch (FirebaseAuthException e) {
            log.warn("No se pudo actualizar la contraseña espejo en Firebase del uid {}: {}", uid, e.getMessage());
        }
    }

    public String uidDeToken(String idToken) {
        if (!FirebaseConfig.disponible()) {
            return null;
        }
        try {
            return FirebaseAuth.getInstance().verifyIdToken(idToken).getUid();
        } catch (FirebaseAuthException | IllegalArgumentException e) {
            log.info("idToken de Firebase inválido al confirmar un cambio de perfil: {}", e.getMessage());
            return null;
        }
    }
}
