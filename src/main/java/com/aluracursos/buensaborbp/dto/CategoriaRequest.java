package com.aluracursos.buensaborbp.dto;

import com.aluracursos.buensaborbp.entity.Enums.TipoCategoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
    @NotBlank(message = "La denominación es obligatoria")
    @Size(max = 60, message = "La denominación no puede tener más de 60 caracteres")
    String denominacion,

    Long idCategoriaPadre,

    // Opcional: null = PRODUCTO. Una subcategoría siempre hereda el tipo de su padre.
    TipoCategoria tipo,

    // Opcional: null = se deja como está (pública al crearla).
    Boolean publico,

    // Ícono (URL https de Cloudinary). null = sin ícono / se saca el que tenía.
    @Size(max = 500, message = "La URL del ícono es demasiado larga")
    String imagenUrl
) {
    // Los requests de Insumo/Producto anidan una categoría solo para referenciarla por id.
    public CategoriaRequest(String denominacion, Long idCategoriaPadre) {
        this(denominacion, idCategoriaPadre, null, null, null);
    }

    public CategoriaRequest(String denominacion, Long idCategoriaPadre, TipoCategoria tipo) {
        this(denominacion, idCategoriaPadre, tipo, null, null);
    }
}
