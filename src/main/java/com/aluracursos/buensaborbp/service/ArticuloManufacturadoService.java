package com.aluracursos.buensaborbp.service;

import org.springframework.stereotype.Service;
import com.aluracursos.buensaborbp.dto.ArticuloManufacturadoFullResponse;
import com.aluracursos.buensaborbp.dto.ArticuloManufacturadoBaseResponse;
import com.aluracursos.buensaborbp.dto.ArticuloManufacturadoRequest;
import com.aluracursos.buensaborbp.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
public interface ArticuloManufacturadoService {
    Page<ArticuloManufacturadoBaseResponse> getAll();
    PageResponse<ArticuloManufacturadoBaseResponse> getAllAdmin(String busqueda, Pageable pageable);
    ArticuloManufacturadoFullResponse getById(Long id);
    ArticuloManufacturadoFullResponse crearManufacturado(ArticuloManufacturadoRequest request);
    ArticuloManufacturadoFullResponse update(Long id, ArticuloManufacturadoRequest request);
    void delete(Long id);

    Page<ArticuloManufacturadoBaseResponse> getActivos();
    Page<ArticuloManufacturadoBaseResponse> getSemielaborados();
    PageResponse<com.aluracursos.buensaborbp.dto.SemielaboradoAdminResponse> getSemielaboradosAdmin(String busqueda, Pageable pageable);
    Boolean verificarStockParaVenta(Long manufacturadoId, Integer cantidadDeseada);
}
