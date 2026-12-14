package com.aluracursos.buensaborbp.service;

import java.util.List;

import com.aluracursos.buensaborbp.dto.DomicilioBaseResponse;
import com.aluracursos.buensaborbp.dto.DomicilioFullResponse;
import com.aluracursos.buensaborbp.dto.DomicilioRequest;
import com.aluracursos.buensaborbp.entity.Domicilio;

public interface DomicilioService extends BaseService<Domicilio, Long>{
DomicilioFullResponse crearDomicilio(DomicilioRequest request);
DomicilioFullResponse actualizarDomicilio(Long id, DomicilioRequest request);
DomicilioBaseResponse buscarDomicilioID(Long id);
List<DomicilioBaseResponse> mostrarDomicilios();
void desactivarDomicilio(Long id);
}