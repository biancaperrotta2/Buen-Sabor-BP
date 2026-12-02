package com.aluracursos.buensaborbp.entity.Enums;

// PRODUCTO: lo que ve el cliente en el menú (Hamburguesas, Pizzas...). INSUMO: agrupa la
// materia prima por tipo de ingrediente (Lácteos, Carnes...), no por el producto que la usa
// — esa relación ya la da la receta de cada producto. SEMIELABORADO: preparaciones propias de
// la cocina (masas, medallones...), separadas de la materia prima comprada.
public enum TipoCategoria {
    PRODUCTO,
    INSUMO,
    SEMIELABORADO
}
