package com.aluracursos.buensaborbp.configuracion;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;

// Inicializa el SDK de administración de Firebase (usado para la recuperación de
// contraseña: crear el usuario espejo al registrarse y verificar el idToken que
// devuelve Firebase después del login/reseteo). La clave de la cuenta de servicio
// es secreta y no se versiona (ver .gitignore).
//
// Es OPCIONAL: sin src/main/resources/firebase-service-account.json la aplicación arranca
// igual (así se puede levantar el proyecto recién clonado). Lo único que no funciona es
// "¿Olvidaste tu contraseña?" y la cuenta espejo al registrarse; queda avisado en el log.
@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);
    private static final String ARCHIVO = "firebase-service-account.json";

    @PostConstruct
    void inicializar() throws IOException {
        if (disponible()) {
            return;
        }
        ClassPathResource clave = new ClassPathResource(ARCHIVO);
        if (!clave.exists()) {
            log.warn("No está {}: Firebase queda desactivado (no funciona \"¿Olvidaste tu contraseña?\" "
                    + "ni la cuenta espejo al registrarse). El resto del sistema funciona normalmente.", ARCHIVO);
            return;
        }
        try (InputStream serviceAccount = clave.getInputStream()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();
            FirebaseApp.initializeApp(options);
        }
    }

    // true si el SDK quedó inicializado (hay clave de cuenta de servicio).
    public static boolean disponible() {
        return !FirebaseApp.getApps().isEmpty();
    }
}
