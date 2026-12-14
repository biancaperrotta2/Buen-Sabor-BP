package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
    @NotBlank(message = "La denominación es obligatoria")
    @Size(max = 60, message = "La denominación no puede tener más de 60 caracteres")
    String denominacion,

    Long idCategoriaPadre,

    TipoCategoria tipo,

    Boolean publico,

    @Size(max = 500, message = "La URL del ícono es demasiado larga")
    String imagenUrl
) {
    public CategoriaRequest(String denominacion, Long idCategoriaPadre) {
        this(denominacion, idCategoriaPadre, null, null, null);
    }

    public CategoriaRequest(String denominacion, Long idCategoriaPadre, TipoCategoria tipo) {
        this(denominacion, idCategoriaPadre, tipo, null, null);
    }
}
