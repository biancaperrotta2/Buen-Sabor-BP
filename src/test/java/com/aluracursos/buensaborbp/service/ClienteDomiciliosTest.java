package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.DomicilioBaseResponse;
import com.aluracursos.buensaborbp.dto.DomicilioFullResponse;
import com.aluracursos.buensaborbp.dto.DomicilioRequest;
import com.aluracursos.buensaborbp.entity.Ciudad;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.Domicilio;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.mapper.ClienteMapper;
import com.aluracursos.buensaborbp.mapper.DomicilioMapperImpl;
import com.aluracursos.buensaborbp.repository.CiudadRepository;
import com.aluracursos.buensaborbp.repository.ClienteRepository;
import com.aluracursos.buensaborbp.repository.DomicilioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// "Mis direcciones" (historia #7): listar solo las activas, editar y borrar (baja lógica) solo las propias.
@ExtendWith(MockitoExtension.class)
class ClienteDomiciliosTest {

    @Mock private ClienteRepository clienteRepository;
    @Mock private ClienteMapper clienteMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private DomicilioRepository domicilioRepository;
    @Mock private CiudadRepository ciudadRepository;
    @Mock private FirebaseUserMirrorService firebase;

    private ClienteServiceImpl service;
    private Cliente cliente;
    private Domicilio casa;
    private Domicilio vieja;
    private final Ciudad maipu = Ciudad.builder().id(3L).nombre("Maipú").costoEnvio(BigDecimal.valueOf(2000)).build();
    private final Ciudad godoyCruz = Ciudad.builder().id(4L).nombre("Godoy Cruz").costoEnvio(BigDecimal.valueOf(1500)).build();

    @BeforeEach
    void setUp() {
        service = new ClienteServiceImpl(clienteRepository, clienteMapper, passwordEncoder, domicilioRepository,
                new DomicilioMapperImpl(), ciudadRepository, firebase);
        casa = Domicilio.builder().id(1L).alias("Casa").calle("San Martín").numero("454").ciudad(maipu)
                .latitud(-32.98).longitud(-68.78).activo(true).build();
        vieja = Domicilio.builder().id(2L).alias("Vieja").calle("Belgrano").numero("10").ciudad(maipu).activo(false).build();
        cliente = new Cliente();
        cliente.setId_usuario(10L);
        cliente.setDomicilio(new ArrayList<>(List.of(casa, vieja)));
        lenient().when(clienteRepository.findById(10L)).thenReturn(Optional.of(cliente));
        lenient().when(domicilioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private DomicilioRequest pedido(Long idCiudad) {
        return new DomicilioRequest("Perú", "1200", null, "2", "B", idCiudad, "Rejas negras", "Trabajo",
                "Luzuriaga", -32.95, -68.80);
    }

    @Test
    @DisplayName("Mis direcciones lista solo las activas, con ciudad, costo de envío y coordenadas")
    void misDomicilios_soloActivas() {
        List<DomicilioBaseResponse> lista = service.misDomicilios(10L);

        assertThat(lista).extracting(DomicilioBaseResponse::alias).containsExactly("Casa");
        assertThat(lista.get(0).idCiudad()).isEqualTo(3L);
        assertThat(lista.get(0).costoEnvio()).isEqualByComparingTo("2000");
        assertThat(lista.get(0).latitud()).isEqualTo(-32.98);
    }

    @Test
    @DisplayName("Editar cambia todos los campos y la ciudad (y con ella el costo de envío)")
    void editar() {
        when(ciudadRepository.findById(4L)).thenReturn(Optional.of(godoyCruz));
        DomicilioFullResponse r = service.editarDomicilio(10L, 1L, pedido(4L));

        assertThat(r.id()).isEqualTo(1L);
        assertThat(r.alias()).isEqualTo("Trabajo");
        assertThat(r.calle()).isEqualTo("Perú");
        assertThat(r.departamento()).isEqualTo("B");
        assertThat(r.localidad()).isEqualTo("Luzuriaga");
        assertThat(r.ciudad()).isEqualTo("Godoy Cruz");
        assertThat(r.costoEnvio()).isEqualByComparingTo("1500");
        assertThat(casa.isActivo()).isTrue();
    }

    @Test
    @DisplayName("No se puede editar ni borrar una dirección ajena o ya borrada")
    void soloPropiasYActivas() {
        assertThrows(EntityNotFoundException.class, () -> service.editarDomicilio(10L, 99L, pedido(3L)));
        assertThrows(EntityNotFoundException.class, () -> service.eliminarDomicilio(10L, 2L));
        verify(domicilioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Borrar es una baja lógica: la fila sigue para los pedidos viejos")
    void eliminar_bajaLogica() {
        service.eliminarDomicilio(10L, 1L);

        assertThat(casa.isActivo()).isFalse();
        verify(domicilioRepository).save(casa);
        verify(domicilioRepository, never()).delete(any(Domicilio.class));
    }
}
