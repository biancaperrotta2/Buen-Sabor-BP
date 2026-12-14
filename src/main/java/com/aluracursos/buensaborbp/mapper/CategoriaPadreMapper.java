package com.aluracursos.buensaborbp.mapper;

import com.aluracursos.buensaborbp.dto.CategoriaBaseResponse;
import com.aluracursos.buensaborbp.dto.CategoriaPadreDto;
import com.aluracursos.buensaborbp.entity.Categoria;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoriaPadreMapper {
    @Mapping(target = "subcategorias", qualifiedByName = "categoriaBaseSinPadre")
    CategoriaPadreDto toResponse(Categoria entity);

    List<CategoriaPadreDto> toDTOResponseList(List<Categoria> entities);

    @Named("categoriaBaseSinPadre")
    @Mapping(target = "categoriaPadre", ignore = true)
    CategoriaBaseResponse toBaseResponseSinPadre(Categoria entity);
}
