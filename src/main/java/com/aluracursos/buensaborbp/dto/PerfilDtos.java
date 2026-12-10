package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// DTOs de "Mi perfil": cliente (historia #6, figuras 10 y 11) y empleado (historias #31 a #33,
// figuras 71 a 73). En los cambios que piden la contraseña actual, firebaseIdToken es opcional:
// lo manda el frontend solo si la contraseña de nuestra base no coincidió y el usuario la había
// cambiado con "¿Olvidaste tu contraseña?" (esa clave vive en Firebase).
public final class PerfilDtos {

    private PerfilDtos() {}

    private static final String TELEFONO = "^\\+?[0-9 ()-]{7,20}$";
    private static final String MENSAJE_TELEFONO = "El teléfono solo puede tener números, espacios, guiones y un + al inicio (7 a 20 caracteres)";

    // cuentaGoogle: entra con Google, así que no tiene email ni contraseña propios para cambiar.
    // cuentaFirebase: tiene cuenta espejo en Firebase ("¿Olvidaste tu contraseña?"); solo entonces
    // el frontend reintenta con Firebase si la contraseña de nuestra base no coincide.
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

    // Formulario "Editar perfil" del cliente: se guarda con "Guardar cambios", sin contraseña.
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

    // Diálogo "Editar teléfono" del empleado (figura 72).
    public record TelefonoRequest(
            @NotBlank(message = "El teléfono es obligatorio")
            @Pattern(regexp = TELEFONO, message = MENSAJE_TELEFONO)
            String telefono,

            @NotBlank(message = "Ingresá tu contraseña actual")
            String contrasenaActual,

            String firebaseIdToken
    ) {}

    // Diálogo "Editar email" del cliente (figura 11).
    public record EmailRequest(
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "El email no tiene un formato válido")
            String nuevoEmail,

            @NotBlank(message = "Ingresá tu contraseña para confirmar")
            String contrasena,

            String firebaseIdToken
    ) {}

    // Diálogo "Editar contraseña" (figura x del cliente y figura 73 del empleado).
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

    // "Eliminar cuenta": la contraseña actual confirma (no hace falta para una cuenta de Google).
    public record EliminarCuentaRequest(
            String contrasenaActual,
            String firebaseIdToken
    ) {}
}
