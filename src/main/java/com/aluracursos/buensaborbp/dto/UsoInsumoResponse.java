package com.aluracursos.buensaborbp.dto;

import java.util.List;

public record UsoInsumoResponse(
        List<RecetaQueLoUsa> recetas,
        List<String> promociones
) {
    public record RecetaQueLoUsa(Long idProducto, String producto, Double cantidad) {}
}
