package com.aluracursos.buensaborbp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Formulario de registro del cliente (historia #4, figura 6): Nombre completo, Teléfono, Email y
// Contraseña. El nombre de usuario se genera a partir del email (se ingresa siempre con el email).
public record RegistroClienteRequest(
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre completo no puede tener más de 120 caracteres")
        @Pattern(regexp = "^\\s*\\S+(\\s+\\S+)+\\s*$", message = "Ingresá tu nombre y tu apellido")
        String nombreCompleto,

        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(regexp = "^\\+?[0-9 ()-]{7,20}$",
                message = "El teléfono solo puede tener números, espacios, guiones y un + al inicio (7 a 20 caracteres)")
        String telefono,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 120, message = "El email no puede tener más de 120 caracteres")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 64, message = "La contraseña debe tener entre 6 y 64 caracteres")
        String password
) {}
