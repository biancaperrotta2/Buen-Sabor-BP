package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PerfilDtos {

    private PerfilDtos() {}

    private static final String TELEFONO = "^\\+?[0-9 ()-]{7,20}$";
    private static final String MENSAJE_TELEFONO = "El teléfono solo puede tener números, espacios, guiones y un + al inicio (7 a 20 caracteres)";

    public record PerfilResponse(
            Long id,
            String nombre,
            String apellido,
            String email,
            String telefono,
            String rol,
            boolean esCliente,
            boolean cuentaGoogle,
            boolean cuentaFirebase
    ) {}

    public record DatosRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 60, message = "El nombre no puede tener más de 60 caracteres")
            String nombre,

            @NotBlank(message = "El apellido es obligatorio")
            @Size(max = 60, message = "El apellido no puede tener más de 60 caracteres")
            String apellido,

            @NotBlank(message = "El teléfono es obligatorio")
            @Pattern(regexp = TELEFONO, message = MENSAJE_TELEFONO)
            String telefono
    ) {}

    public record TelefonoRequest(
            @NotBlank(message = "El teléfono es obligatorio")
            @Pattern(regexp = TELEFONO, message = MENSAJE_TELEFONO)
            String telefono,

            @NotBlank(message = "Ingresá tu contraseña actual")
            String contrasenaActual,

            String firebaseIdToken
    ) {}

    public record EmailRequest(
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no tiene un formato válido")
            String nuevoEmail,

            @NotBlank(message = "Ingresá tu contraseña para confirmar")
            String contrasena,

            String firebaseIdToken
    ) {}

    public record ContrasenaRequest(
            @NotBlank(message = "Ingresá tu contraseña actual")
            String contrasenaActual,

            @NotBlank(message = "Ingresá la nueva contraseña")
            @Size(min = 6, message = "La nueva contraseña debe tener al menos 6 caracteres")
            String nuevaContrasena,

            @NotBlank(message = "Confirmá la nueva contraseña")
            String confirmacion,

            String firebaseIdToken
    ) {}

    public record EliminarCuentaRequest(
            String contrasenaActual,
            String firebaseIdToken
    ) {}
}
