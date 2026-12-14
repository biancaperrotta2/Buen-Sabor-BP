package com.aluracursos.buensaborbp.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.aluracursos.buensaborbp.dto.PromocionRequest;
import com.aluracursos.buensaborbp.entity.Promocion;
import com.aluracursos.buensaborbp.dto.PageResponse;
import com.aluracursos.buensaborbp.dto.PromocionBaseResponse;
import com.aluracursos.buensaborbp.dto.PromocionFullResponse;


public interface PromocionService extends BaseService<Promocion, Long> {

    PromocionFullResponse crearPromocion(PromocionRequest request);

    PromocionFullResponse actualizarPromocion(Long id, PromocionRequest request);

    PromocionFullResponse buscarPorIdFull(Long id);

    List<PromocionBaseResponse> listarParaMenu();

    List<PromocionFullResponse> listarTodoParaAdmin();

    PageResponse<PromocionBaseResponse> listarAdmin(String busqueda, Pageable pageable);

    void cambiarEstadoHabilitacion(Long id);
}