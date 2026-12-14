package com.aluracursos.buensaborbp.exception;

public class ContrasenaIncorrectaException extends RuntimeException {
    public ContrasenaIncorrectaException() {
        super("La contraseña actual es incorrecta");
    }
}
