package com.aluracursos.buensaborbp.infra.security;

import com.aluracursos.buensaborbp.configuracion.FirebaseConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Crea, para cada Cliente que se registra con email/contraseña, un usuario espejo en
// Firebase Authentication con la misma contraseña. Es lo que permite que exista una
// cuenta ahí para cuando el cliente use "¿Olvidaste tu contraseña?" (Firebase no puede
// mandar un mail de reseteo a un usuario que no tiene registrado).
@Service
public class FirebaseUserMirrorService {

    private static final Logger log = LoggerFactory.getLogger(FirebaseUserMirrorService.class);

    // Si falla (ej. el email ya existe en Firebase por otra causa), no debe romper el
    // registro local: la cuenta espejo se puede reintentar/crear después si hace falta.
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

    // Cambio de email desde "Mi perfil": si Firebase no lo acepta, el cambio NO se hace (si no,
    // "¿Olvidaste tu contraseña?" mandaría el mail a la dirección vieja).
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

    // Cambio de contraseña desde "Mi perfil": mantiene la cuenta espejo con la misma clave. Si
    // falla no frena el cambio (la contraseña real es la de nuestra base); queda en el log.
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

    // Para quien reseteó la contraseña con Firebase (la de nuestra base quedó vieja): el frontend
    // inicia sesión en Firebase con la contraseña que escribió y manda el idToken como prueba.
    // Devuelve el uid si el token es válido, o null si no lo es.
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
