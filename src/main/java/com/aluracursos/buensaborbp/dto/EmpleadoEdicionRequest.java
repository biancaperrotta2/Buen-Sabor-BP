package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// Diálogo "Editar Empleado" (historia #17, figura 46): el administrador cambia cargo, email y
// teléfono. Nombre y contraseña no se tocan acá (la contraseña la cambia cada empleado desde Mi perfil).
public record EmpleadoEdicionRequest(
    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no tiene un formato válido")
    String email,

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "^\\+?[0-9 ()-]{7,20}$",
             message = "El teléfono solo puede tener números, espacios, guiones y un + al inicio (7 a 20 caracteres)")
    String telefono,

    @NotNull(message = "El cargo es obligatorio")
    Rol rol
) {}
