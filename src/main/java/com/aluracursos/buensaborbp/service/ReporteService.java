package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.Agrupacion;
import com.aluracursos.buensaborbp.dto.ArticuloInsumoBaseResponse;
import com.aluracursos.buensaborbp.dto.ArticuloStockResponse;
import com.aluracursos.buensaborbp.dto.CategoriaStock;
import com.aluracursos.buensaborbp.dto.IngresoPeriodoResponse;
import com.aluracursos.buensaborbp.dto.NivelStock;
import com.aluracursos.buensaborbp.dto.OrdenesPorClienteResponse;
import com.aluracursos.buensaborbp.dto.RankingProductoResponse;
import com.aluracursos.buensaborbp.dto.ResumenIngresosResponse;

import java.time.LocalDate;
import java.util.List;

public interface ReporteService {
    List<RankingProductoResponse> rankingProductos(LocalDate desde, LocalDate hasta);

    List<IngresoPeriodoResponse> ingresosPorPeriodo(LocalDate desde, LocalDate hasta, Agrupacion agrupacion);

    List<OrdenesPorClienteResponse> ordenesPorCliente(LocalDate desde, LocalDate hasta);

    List<ArticuloInsumoBaseResponse> stockBajoMinimo();

    List<ArticuloStockResponse> stockPorNivel(CategoriaStock categoria, NivelStock nivel);

    ResumenIngresosResponse resumenIngresos(LocalDate desde, LocalDate hasta);

    com.aluracursos.buensaborbp.dto.VentasDiaResponse ventasDia(LocalDate fecha);
}
