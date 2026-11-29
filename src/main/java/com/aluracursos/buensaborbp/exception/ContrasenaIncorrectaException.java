package com.aluracursos.buensaborbp.exception;

// La contraseña actual que se pidió para confirmar un cambio de perfil no coincide. Va como 422
// (no 401) a propósito: un 401 hace que el frontend cierre la sesión, y acá la sesión es válida.
// El frontend también usa este código para reintentar con Firebase (ver PerfilService).
public class ContrasenaIncorrectaException extends RuntimeException {
    public ContrasenaIncorrectaException() {
        super("La contraseña actual es incorrecta");
    }
}
