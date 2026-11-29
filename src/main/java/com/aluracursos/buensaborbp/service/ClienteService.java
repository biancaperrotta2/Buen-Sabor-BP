package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.dto.ClienteRequest;
import com.aluracursos.buensaborbp.dto.ClienteFullResponse;
import com.aluracursos.buensaborbp.dto.ClienteBaseResponse;
import com.aluracursos.buensaborbp.dto.DomicilioBaseResponse;
import com.aluracursos.buensaborbp.dto.DomicilioFullResponse;
import com.aluracursos.buensaborbp.dto.DomicilioRequest;
import com.aluracursos.buensaborbp.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ClienteService extends BaseService<Cliente, Long> {
    ClienteFullResponse crearCliente(ClienteRequest request);
    ClienteFullResponse actualizarCliente(Long id, ClienteRequest request);
    ClienteBaseResponse buscarClienteID(Long id);
    PageResponse<ClienteBaseResponse> mostrarClientes(String busqueda, Pageable pageable);
    void desactivarCliente(Long id);
    void reactivarCliente(Long id);

    // Crea un domicilio nuevo y lo agrega a la lista de domicilios guardados del cliente,
    // en un solo paso (lo necesita el checkout: un pedido solo puede usar un domicilio propio).
    DomicilioFullResponse agregarDomicilio(Long clienteId, DomicilioRequest request);

    // Solo las activas: borrar una dirección la desactiva (los pedidos viejos la siguen referenciando).
    List<DomicilioBaseResponse> misDomicilios(Long clienteId);

    // "Mis direcciones" (historia #7): editar o borrar una dirección propia.
    DomicilioFullResponse editarDomicilio(Long clienteId, Long domicilioId, DomicilioRequest request);

    void eliminarDomicilio(Long clienteId, Long domicilioId);
}
