package com.aluracursos.buensaborbp.service;

import java.util.List;
import com.aluracursos.buensaborbp.dto.CategoriaBaseResponse;
import com.aluracursos.buensaborbp.dto.CategoriaFullResponse;
import com.aluracursos.buensaborbp.dto.CategoriaRequest;
import com.aluracursos.buensaborbp.dto.PageResponse;
import com.aluracursos.buensaborbp.entity.Categoria;
import org.springframework.data.domain.Pageable;

public interface CategoriaService extends BaseService<Categoria, Long>{
    CategoriaFullResponse crearCategoria(CategoriaRequest request);
    CategoriaFullResponse actualizarCategoria(Long id, CategoriaRequest request);
    CategoriaBaseResponse buscarCategoriaID(Long id);
    List<CategoriaBaseResponse> mostrarCategorias();
    PageResponse<com.aluracursos.buensaborbp.dto.CategoriaAdminResponse> mostrarCategoriasAdmin(
            String busqueda, com.aluracursos.buensaborbp.entity.Enums.TipoCategoria tipo, Pageable pageable);
    List<CategoriaBaseResponse> listarHijas(Long categoriaPadreId);
    void desactivarCategoria(Long id);
}
