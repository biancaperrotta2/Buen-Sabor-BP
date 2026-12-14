package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.PedidoBaseResponse;
import com.aluracursos.buensaborbp.dto.VerificacionPagoResponse;
import com.aluracursos.buensaborbp.dto.PedidoCajaResponse;
import com.aluracursos.buensaborbp.dto.PedidoCocinaResponse;
import com.aluracursos.buensaborbp.dto.PedidoEntregaResponse;
import com.aluracursos.buensaborbp.dto.PedidoFullResponse;
import com.aluracursos.buensaborbp.dto.PedidoRequest;
import com.aluracursos.buensaborbp.dto.PreferenciaPagoResponse;
import com.aluracursos.buensaborbp.dto.PagoCriptoResponse;
import com.aluracursos.buensaborbp.dto.PageResponse;
import com.aluracursos.buensaborbp.dto.PedidoGestionResponse;
import com.aluracursos.buensaborbp.dto.PedidoTablaResponse;
import com.aluracursos.buensaborbp.entity.Usuario;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.aluracursos.buensaborbp.entity.Carrito;
import com.aluracursos.buensaborbp.entity.DetalleMercadoPago;
import com.aluracursos.buensaborbp.entity.Empleado;
import com.aluracursos.buensaborbp.entity.Enums.Estado;
import com.aluracursos.buensaborbp.entity.Enums.EstadoPago;
import com.aluracursos.buensaborbp.entity.Enums.FormaPago;
import com.aluracursos.buensaborbp.entity.Enums.TipoEnvio;
import com.aluracursos.buensaborbp.entity.Pedido;
import com.aluracursos.buensaborbp.mapper.PedidoMapper;
import com.aluracursos.buensaborbp.repository.FacturaRepository;
import com.aluracursos.buensaborbp.repository.PedidoRepository;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferencePayerRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import jakarta.persistence.EntityNotFoundException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.aluracursos.buensaborbp.repository.CarritoRepository;
import com.aluracursos.buensaborbp.repository.ClienteRepository;
import com.aluracursos.buensaborbp.repository.DomicilioRepository;
import com.aluracursos.buensaborbp.repository.EmpleadoRepository;
import com.aluracursos.buensaborbp.repository.SucursalRepository;
import com.aluracursos.buensaborbp.entity.Articulo;
import com.aluracursos.buensaborbp.entity.Cliente;
import com.aluracursos.buensaborbp.entity.DetallePedido;
import com.aluracursos.buensaborbp.entity.Domicilio;
import java.time.LocalDate;
import java.time.LocalTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Lógica de los pedidos
@Service
public class PedidoServiceImpl extends BaseServiceImpl<Pedido, Long> implements PedidoService {

    private final PedidoRepository pedidoRepository;
    private final PedidoMapper pedidoMapper;
    private final CarritoRepository carritoRepository;
    private final ClienteRepository clienteRepository;
    private final DomicilioRepository domicilioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final SucursalRepository sucursalRepository;
    private final FacturaService facturaService;
    private final FacturaRepository facturaRepository;
    private final MercadoPagoPagos mercadoPagoPagos;
    private final TiempoEstimadoPedido tiempoEstimadoPedido;
    private final PasarelaCripto pasarelaCripto;

    // a que estados se puede pasar desde cada estado
    private static final Map<Estado, Set<Estado>> TRANSICIONES_VALIDAS = Map.of(
            Estado.PENDIENTE, Set.of(Estado.EN_PROCESO, Estado.CANCELADO),
            Estado.EN_PROCESO, Set.of(Estado.DEMORADO, Estado.PREPARADO, Estado.CANCELADO),
            Estado.DEMORADO, Set.of(Estado.DEMORADO, Estado.PREPARADO, Estado.CANCELADO),
            Estado.PREPARADO, Set.of(Estado.ENTREGADO, Estado.CANCELADO),
            Estado.EN_CAMINO, Set.of(Estado.CANCELADO),
            Estado.ENTREGADO, Set.of(),
            Estado.CANCELADO, Set.of()
    );

    @Value("${mercadopago.back-url-success:}")
    private String backUrlSuccess;

    @Value("${mercadopago.back-url-pending:}")
    private String backUrlPending;

    @Value("${mercadopago.back-url-failure:}")
    private String backUrlFailure;

    @Value("${cripto.cotizacion-usd:1500}")
    private BigDecimal cotizacionUsd;

    @Value("${coingate.callback-url:}")
    private String callbackCripto;

    public PedidoServiceImpl(PedidoRepository pedidoRepository,
                             PedidoMapper pedidoMapper,
                             CarritoRepository carritoRepository,
                             ClienteRepository clienteRepository,
                             DomicilioRepository domicilioRepository,
                             EmpleadoRepository empleadoRepository,
                             SucursalRepository sucursalRepository,
                             FacturaService facturaService,
                             FacturaRepository facturaRepository,
                             MercadoPagoPagos mercadoPagoPagos,
                             TiempoEstimadoPedido tiempoEstimadoPedido,
                             PasarelaCripto pasarelaCripto) {
        super(pedidoRepository);
        this.pedidoRepository = pedidoRepository;
        this.pedidoMapper = pedidoMapper;
        this.carritoRepository = carritoRepository;
        this.clienteRepository = clienteRepository;
        this.domicilioRepository = domicilioRepository;
        this.empleadoRepository = empleadoRepository;
        this.sucursalRepository = sucursalRepository;
        this.facturaService = facturaService;
        this.facturaRepository = facturaRepository;
        this.mercadoPagoPagos = mercadoPagoPagos;
        this.tiempoEstimadoPedido = tiempoEstimadoPedido;
        this.pasarelaCripto = pasarelaCripto;
    }

    // Método para crear pedido
    @Override
    @Transactional
    public PedidoFullResponse crearPedido(PedidoRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Cliente cliente = clienteRepository.findByUsuario(username)
            .orElseThrow(() -> new EntityNotFoundException("Cliente no vinculado a la cuenta: " + username));

        Carrito carrito = carritoRepository.findByClienteId(cliente.getId_usuario())
            .orElseThrow(() -> new IllegalStateException("El carrito está vacío"));
        if (carrito.getItems().isEmpty()) {
            throw new IllegalStateException("El carrito está vacío");
        }

        Domicilio domicilio = null;
        String domicilioSnapshot = "Retiro en el local";
        String aclaracionDomicilio = textoOpcional(request.aclaracionDomicilio());
        if (request.tipoEnvio() == TipoEnvio.DELIVERY) {
            if (request.idDomicilio() == null) {
                throw new IllegalArgumentException("El domicilio es obligatorio para un envío a domicilio");
            }
            Domicilio domicilioEncontrado = domicilioRepository.findById(request.idDomicilio())
                .orElseThrow(() -> new EntityNotFoundException("Domicilio no encontrado"));

            boolean esDomicilioDelCliente = cliente.getDomicilio() != null
                    && cliente.getDomicilio().stream().anyMatch(d -> d.getId().equals(domicilioEncontrado.getId()));
            if (!esDomicilioDelCliente) {
                throw new AccessDeniedException("El domicilio indicado no pertenece al cliente");
            }
            if (!domicilioEncontrado.isActivo()) {
                throw new IllegalArgumentException("Esa dirección fue eliminada. Elegí otra en el carrito.");
            }
            domicilio = domicilioEncontrado;
            domicilioSnapshot = domicilio.getCalle() + " " + domicilio.getNumero();
            if (aclaracionDomicilio == null) {
                aclaracionDomicilio = textoOpcional(domicilio.getAclaraciones());
            }
        }

        validarHorarioDeAtencion();

        Pedido pedido = Pedido.builder()
            .fechaPedido(LocalDate.now())
            .estado(Estado.PENDIENTE)
            .estadoPago(EstadoPago.PENDIENTE)
            .tipoEnvio(request.tipoEnvio())
            .formaPago(request.formaPago())
            .aclaracionDomicilio(aclaracionDomicilio)
            .aclaraciones(textoOpcional(request.aclaraciones()))
            .cliente(cliente)
            .domicilio(domicilio)
            .domicilioSnapshot(domicilioSnapshot)
            .latitudEntrega(domicilio != null ? domicilio.getLatitud() : null)
            .longitudEntrega(domicilio != null ? domicilio.getLongitud() : null)
            .detallePedidos(new ArrayList<>())
            .build();

        sucursalRepository.findByActivoTrue().stream().findFirst().ifPresent(pedido::setSucursal);
        pedido.registrarEstado(Estado.PENDIENTE, nombreDe(cliente));

        carrito.getItems().forEach(item -> {
            Articulo articulo = item.getArticulo();

            DetallePedido detalle = DetallePedido.builder()
                .articulo(articulo)
                .cantidad(item.getCantidad())
                .subtotal(articulo.getPrecioVenta().multiply(BigDecimal.valueOf(item.getCantidad())))
                .pedido(pedido)
                .build();

            pedido.getDetallePedidos().add(detalle);
        });

        if (request.tipoEnvio() == TipoEnvio.DELIVERY) {
            BigDecimal costoEnvio = domicilio.getCiudad().getCostoEnvio();
            pedido.setGastosEnvio(costoEnvio != null ? costoEnvio : BigDecimal.ZERO);
        }

        pedido.calcularTotal();
        pedido.calcularCostoTotal();
        // se reserva el stock al hacer el pedido asi no lo usa otro mientras esta pendiente
        pedido.reservarStock();
        pedido.setHoraEstimadaFinalizacion(tiempoEstimadoPedido.calcular(pedido, LocalTime.now()));

        Pedido guardado = pedidoRepository.save(pedido);

        carrito.getItems().clear();
        carritoRepository.save(carrito);

        return pedidoMapper.toFullResponse(guardado);
    }

    private void validarHorarioDeAtencion() {
        sucursalRepository.findByActivoTrue().stream().findFirst().ifPresent(sucursal -> {
            LocalTime ahora = LocalTime.now();
            if (!sucursal.estaAbierta(ahora)) {
                throw new IllegalStateException("El local está cerrado. Horario de atención: "
                        + sucursal.getHorarioApertura() + " a " + sucursal.getHorarioCierre());
            }
        });
    }

    // Método para estimar hora
    @Override
    @Transactional(readOnly = true)
    public com.aluracursos.buensaborbp.dto.EstimacionResponse estimarHora(com.aluracursos.buensaborbp.dto.EstimacionRequest request) {
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        request.items().forEach(i -> cantidades.merge(i.idArticulo(), i.cantidad(), Integer::sum));
        LocalTime ahora = LocalTime.now();
        LocalTime hora = tiempoEstimadoPedido.estimar(cantidades, request.tipoEnvio(), ahora);
        return new com.aluracursos.buensaborbp.dto.EstimacionResponse(hora,
                (int) java.time.Duration.between(ahora, hora).toMinutes() + (hora.isBefore(ahora) ? 24 * 60 : 0));
    }

    // Método para buscar pedido por id
    @Override
    @Transactional(readOnly = true)
    public PedidoFullResponse buscarPedidoPorId(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));
        return pedidoMapper.toFullResponse(pedido);
    }

    // Método para cambiar estado
    @Override
    @Transactional
    public PedidoFullResponse cambiarEstado(Long id, Estado nuevoEstado) {
        Pedido pedido = pedidoRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));

        Estado estadoAnterior = pedido.getEstado();
        validarTransicion(estadoAnterior, nuevoEstado);
        validarPermisoDeRol(pedido, nuevoEstado);

        if (nuevoEstado == Estado.ENTREGADO && pedido.getTipoEnvio() == TipoEnvio.DELIVERY) {
            throw new IllegalStateException(
                "Un pedido con envío a domicilio se entrega desde el flujo del repartidor (PATCH /pedidos/{id}/entregar), no desde este endpoint");
        }

        // si es pago online no se puede aceptar hasta que este pagado
        if (nuevoEstado == Estado.EN_PROCESO && pedido.getFormaPago().esOnline()
                && pedido.getEstadoPago() != EstadoPago.PAGADO) {
            throw new IllegalStateException(
                "Este pedido se paga con " + nombrePasarela(pedido) + " y todavía no está confirmado el pago; no se puede aceptar.");
        }

        if (nuevoEstado == Estado.CANCELADO && pedido.getFormaPago().esOnline()
                && pedido.getEstadoPago() == EstadoPago.PAGADO) {
            throw new IllegalStateException(
                "Este pedido ya está pagado con " + nombrePasarela(pedido) + "; cancelalo con Rechazar para que se reintegre el pago.");
        }

        aplicarCambioEstado(pedido, nuevoEstado);

        return pedidoMapper.toFullResponse(pedidoRepository.save(pedido));
    }

    // Método para rechazar pedido
    @Override
    @Transactional
    public PedidoFullResponse rechazar(Long id, String motivo, boolean reintegroManual) {
        Pedido pedido = pedidoRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));

        if (pedido.getEstado() != Estado.PENDIENTE) {
            throw new IllegalStateException("Solo se puede rechazar un pedido pendiente; el #" + id + " está " + pedido.getEstado());
        }
        String motivoLimpio = textoOpcional(motivo);
        if (motivoLimpio == null) {
            throw new IllegalArgumentException("Escribí el motivo del rechazo");
        }

        if (pedido.getFormaPago() == FormaPago.CRIPTO && pedido.getEstadoPago() == EstadoPago.PAGADO) {
            pedido.setReintegroPendiente(true);
        }
        if (pedido.getFormaPago() == FormaPago.MERCADO_PAGO && pedido.getEstadoPago() == EstadoPago.PAGADO) {
            if (reintegroManual) {
                pedido.setReintegroPendiente(true);
            } else {
                reintegrarPago(pedido);
            }
        }

        pedido.setMotivoCancelacion(motivoLimpio);
        aplicarCambioEstado(pedido, Estado.CANCELADO);

        return pedidoMapper.toFullResponse(pedidoRepository.save(pedido));
    }

    // Método para listar reintegros pendientes
    @Override
    @Transactional(readOnly = true)
    public List<PedidoCajaResponse> listarReintegrosPendientes() {
        return pedidoMapper.toCajaResponseList(pedidoRepository.findByReintegroPendienteTrueOrderByFechaPedidoAsc());
    }

    // Método para marcar reintegrado
    @Override
    @Transactional
    public PedidoFullResponse marcarReintegrado(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));
        if (!Boolean.TRUE.equals(pedido.getReintegroPendiente())) {
            throw new IllegalStateException("El pedido #" + id + " no tiene un reintegro pendiente");
        }
        pedido.setReintegroPendiente(false);
        pedido.setEstadoPago(EstadoPago.REINTEGRADO);
        return pedidoMapper.toFullResponse(pedidoRepository.save(pedido));
    }

    private static final String SISTEMA = "Sistema";
    private static final List<Estado> ESTADOS_COCINA = List.of(Estado.EN_PROCESO, Estado.DEMORADO);

    // Método para listar ordenes
    @Override
    @Transactional(readOnly = true)
    public PageResponse<PedidoTablaResponse> listarOrdenes(Estado estado, String busqueda, Pageable pageable) {
        String filtro = busqueda != null ? busqueda.trim() : "";
        return PageResponse.de(pedidoRepository.buscarParaOrdenes(estado, filtro, pageable), this::aFila);
    }

    // Método para listar cocina tabla
    @Override
    @Transactional(readOnly = true)
    public PageResponse<PedidoTablaResponse> listarCocinaTabla(String busqueda, Pageable pageable) {
        String filtro = busqueda != null ? busqueda.trim() : "";
        return PageResponse.de(pedidoRepository.buscarEnEstados(ESTADOS_COCINA, filtro, pageable), this::aFila);
    }

    // Método para obtener gestion
    @Override
    @Transactional(readOnly = true)
    public PedidoGestionResponse obtenerGestion(Long id) {
        Pedido p = pedidoRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));
        Rol rol = rolActual();
        if (rol == Rol.COCINERO && !ESTADOS_COCINA.contains(p.getEstado())) {
            throw new org.springframework.security.access.AccessDeniedException("El pedido #" + id + " no está en cocina");
        }

        var cliente = p.getCliente() == null ? null : new PedidoGestionResponse.Cliente(
            nombreDe(p.getCliente()), p.getCliente().getEmail(), p.getCliente().getTelefono());
        var repartidor = p.getRepartidor() == null ? null : new PedidoGestionResponse.Repartidor(
            nombreDe(p.getRepartidor()), p.getRepartidor().getTelefono());
        var historial = p.getHistorial().stream()
            .map(h -> new PedidoGestionResponse.CambioEstado(h.getEstado(), h.getFecha(), h.getUsuario()))
            .toList();

        String direccion = null;
        if (p.getTipoEnvio() == TipoEnvio.DELIVERY) {
            direccion = p.getDomicilio() != null && p.getDomicilio().getCiudad() != null
                ? p.getDomicilioSnapshot() + ", " + p.getDomicilio().getCiudad().getNombre()
                : p.getDomicilioSnapshot();
        }

        return new PedidoGestionResponse(
            p.getId(), p.getFechaPedido(), p.getHoraEstimadaFinalizacion(), p.getEstado(), p.getEstadoPago(),
            p.getFormaPago(), p.getTipoEnvio(), p.getTotal(), p.getGastosEnvio(), p.getDescuento(), direccion,
            p.getTipoEnvio() == TipoEnvio.DELIVERY ? p.getLatitudEntrega() : null,
            p.getTipoEnvio() == TipoEnvio.DELIVERY ? p.getLongitudEntrega() : null,
            cliente, repartidor, historial, datosDePago(p), p.getAclaraciones(),
            pedidoMapper.toItemsCocina(p.getDetallePedidos()),
            p.getFactura() != null ? p.getFactura().getId() : null,
            p.getMotivoCancelacion(), p.getReintegroPendiente(),
            List.copyOf(estadosPermitidos(p, rol)));
    }

    private PedidoTablaResponse aFila(Pedido p) {
        return new PedidoTablaResponse(p.getId(), p.getFechaPedido(), p.getHoraEstimadaFinalizacion(),
            p.getCliente() != null ? nombreDe(p.getCliente()) : null, p.getTipoEnvio(), p.getEstado(),
            p.getEstadoPago(), p.getFormaPago(), p.getTotal(),
            pedidoMapper.toItemsCocina(p.getDetallePedidos()).stream()
                .map(i -> i.cantidad() + " × " + i.nombre())
                .toList(),
            p.getAclaraciones(),
            List.copyOf(estadosPermitidos(p, rolActual())));
    }

    private PedidoGestionResponse.Pago datosDePago(Pedido p) {
        String transaccion = switch (p.getFormaPago()) {
            case MERCADO_PAGO -> p.getDetalleMercadoPago() != null && p.getDetalleMercadoPago().getId_Pago() != null
                ? p.getDetalleMercadoPago().getId_Pago().toString() : null;
            case CRIPTO -> p.getIdOrdenCripto() != null ? "Orden cripto " + p.getIdOrdenCripto() : null;
            default -> null;
        };
        String metodo = switch (p.getFormaPago()) {
            case MERCADO_PAGO -> p.getDetalleMercadoPago() != null && p.getDetalleMercadoPago().getTipoPago() != null
                ? "Mercado Pago (" + p.getDetalleMercadoPago().getTipoPago() + ")" : "Mercado Pago";
            case CRIPTO -> "Criptomonedas";
            default -> "Efectivo";
        };
        return new PedidoGestionResponse.Pago(transaccion, metodo, p.getTotal(), p.getFechaPago());
    }

    java.util.Set<Estado> estadosPermitidos(Pedido pedido, Rol rol) {
        java.util.Set<Estado> validos = new java.util.LinkedHashSet<>(TRANSICIONES_VALIDAS.getOrDefault(pedido.getEstado(), Set.of()));
        if (pedido.getTipoEnvio() == TipoEnvio.DELIVERY) {
            validos.remove(Estado.EN_CAMINO);
            validos.remove(Estado.ENTREGADO);
        }
        if (rol == null || rol == Rol.ADMIN) {
            return validos;
        }
        java.util.Set<Estado> delRol = switch (rol) {
            case COCINERO -> Set.of(Estado.DEMORADO, Estado.PREPARADO);
            case CAJERO -> pedido.getEstado() == Estado.PENDIENTE
                ? Set.of(Estado.EN_PROCESO, Estado.CANCELADO)
                : Set.of(Estado.ENTREGADO);
            default -> Set.of();
        };
        validos.retainAll(delRol);
        return validos;
    }

    private void validarPermisoDeRol(Pedido pedido, Estado nuevoEstado) {
        Rol rol = rolActual();
        if (rol == null || rol == Rol.ADMIN) {
            return;
        }
        if (!estadosPermitidos(pedido, rol).contains(nuevoEstado)) {
            throw new org.springframework.security.access.AccessDeniedException(
                "Con el rol " + rol + " no podés pasar el pedido a " + nuevoEstado);
        }
    }

    private static Usuario usuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Usuario u ? u : null;
    }

    private static Rol rolActual() {
        Usuario u = usuarioAutenticado();
        return u != null ? u.getRol() : null;
    }

    private static String usuarioActual() {
        Usuario u = usuarioAutenticado();
        return u != null ? nombreDe(u) : SISTEMA;
    }

    private static String nombreDe(Usuario u) {
        String nombre = ((u.getNombre() != null ? u.getNombre() : "") + " " + (u.getApellido() != null ? u.getApellido() : "")).trim();
        return nombre.isEmpty() ? u.getUsuario() : nombre;
    }

    // Método para crear pago cripto
    @Override
    @Transactional
    public PagoCriptoResponse crearPagoCripto(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));
        if (pedido.getFormaPago() != FormaPago.CRIPTO) {
            throw new IllegalStateException("El pedido #" + pedidoId + " no se paga con criptomonedas");
        }
        if (pedido.getEstadoPago() == EstadoPago.PAGADO) {
            throw new IllegalStateException("El pedido ya fue pagado");
        }
        if (pedido.getEstado() == Estado.CANCELADO) {
            throw new IllegalStateException("El pedido #" + pedidoId + " está cancelado");
        }

        BigDecimal montoUsd = montoEnDolares(pedido);

        if (pedido.getIdOrdenCripto() != null && pedido.getUrlPagoCripto() != null) {
            PasarelaCripto.OrdenCripto actual = pasarelaCripto.obtenerOrden(pedido.getIdOrdenCripto());
            if (ORDENES_CRIPTO_ABIERTAS.contains(actual.status())) {
                return new PagoCriptoResponse(pedidoId, pedido.getUrlPagoCripto(), montoUsd, cotizacionUsd);
            }
            aplicarEstadoCripto(pedido, actual.status());
            if (pedido.getEstadoPago() == EstadoPago.PAGADO || pedido.getEstado() == Estado.CANCELADO) {
                throw new IllegalStateException("El pago del pedido #" + pedidoId + " ya no está pendiente ("
                        + actual.status() + ")");
            }
        }

        String token = UUID.randomUUID().toString();
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("order_id", pedidoId.toString());
        campos.put("price_amount", montoUsd.toPlainString());
        campos.put("price_currency", "USD");
        campos.put("title", "Pedido #" + pedidoId + " - El Buen Sabor");
        campos.put("description", pedido.getDetallePedidos().stream()
                .map(d -> d.getCantidad() + " x " + (d.getArticulo() != null ? d.getArticulo().getNombre() : "Producto"))
                .collect(java.util.stream.Collectors.joining(", ")));
        campos.put("callback_url", callbackCripto);
        campos.put("success_url", backUrlSuccess + "?external_reference=" + pedidoId);
        campos.put("cancel_url", backUrlFailure + "?external_reference=" + pedidoId);
        campos.put("token", token);

        PasarelaCripto.OrdenCripto orden = pasarelaCripto.crearOrden(campos);
        pedido.setIdOrdenCripto(orden.id());
        pedido.setUrlPagoCripto(orden.paymentUrl());
        pedido.setTokenPagoCripto(token);
        pedidoRepository.save(pedido);

        return new PagoCriptoResponse(pedidoId, orden.paymentUrl(), montoUsd, cotizacionUsd);
    }

    // Método para procesar aviso cripto
    @Override
    @Transactional
    public void procesarAvisoCripto(Long idOrden, String idPedido, String token) {
        if (idOrden == null || idPedido == null) {
            throw new IllegalArgumentException("Aviso de CoinGate incompleto");
        }
        Pedido pedido = pedidoRepository.findById(Long.valueOf(idPedido))
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + idPedido));
        if (pedido.getTokenPagoCripto() == null || !pedido.getTokenPagoCripto().equals(token)) {
            throw new org.springframework.security.access.AccessDeniedException("Token de CoinGate inválido");
        }
        PasarelaCripto.OrdenCripto orden = pasarelaCripto.obtenerOrden(idOrden);
        if (!idPedido.equals(orden.orderId())) {
            throw new IllegalArgumentException("La orden " + idOrden + " de la pasarela cripto no es del pedido #" + idPedido);
        }
        pedido.setIdOrdenCripto(orden.id());
        aplicarEstadoCripto(pedido, orden.status());
    }

    private VerificacionPagoResponse verificarPagoCripto(Pedido pedido) {
        if (pedido.getIdOrdenCripto() == null) {
            return new VerificacionPagoResponse(pedido.getId(), pedido.getEstadoPago(), false);
        }
        PasarelaCripto.OrdenCripto orden = pasarelaCripto.obtenerOrden(pedido.getIdOrdenCripto());
        aplicarEstadoCripto(pedido, orden.status());
        return new VerificacionPagoResponse(pedido.getId(), pedido.getEstadoPago(), true);
    }

    private static final Set<String> ORDENES_CRIPTO_ABIERTAS = Set.of("new", "pending", "confirming");

    private void aplicarEstadoCripto(Pedido pedido, String estadoCoinGate) {
        if (pedido.getEstadoPago() == EstadoPago.REINTEGRADO) {
            return;
        }
        EstadoPago nuevo = mapearEstadoCripto(estadoCoinGate);
        if (pedido.getEstadoPago() == EstadoPago.PAGADO && nuevo != EstadoPago.REINTEGRADO) {
            return;
        }
        pedido.setEstadoPago(nuevo);

        if (nuevo == EstadoPago.PAGADO && pedido.getEstado() == Estado.CANCELADO) {
            pedido.setReintegroPendiente(true);
        }
        if (nuevo == EstadoPago.REINTEGRADO) {
            pedido.setReintegroPendiente(false);
        }
        // si el pago se rechaza el pedido se cancela solo y se libera el stock
        if ((nuevo == EstadoPago.RECHAZADO || nuevo == EstadoPago.REINTEGRADO)
                && pedido.getEstado() != Estado.CANCELADO
                && pedido.getEstado() != Estado.ENTREGADO) {
            aplicarCambioEstado(pedido, Estado.CANCELADO, SISTEMA);
        }
        pedidoRepository.save(pedido);
    }

    private EstadoPago mapearEstadoCripto(String estado) {
        if (estado == null) {
            return EstadoPago.PENDIENTE;
        }
        return switch (estado) {
            case "paid" -> EstadoPago.PAGADO;
            case "new", "pending", "confirming" -> EstadoPago.PENDIENTE;
            case "refunded", "partially_refunded" -> EstadoPago.REINTEGRADO;
            default -> EstadoPago.RECHAZADO;
        };
    }

    private BigDecimal montoEnDolares(Pedido pedido) {
        if (cotizacionUsd == null || cotizacionUsd.signum() <= 0) {
            throw new IllegalStateException("La cotización del dólar para cripto (cripto.cotizacion-usd) no es válida");
        }
        return pedido.getTotal().divide(cotizacionUsd, 2, RoundingMode.HALF_UP);
    }

    private static String nombrePasarela(Pedido pedido) {
        return pedido.getFormaPago() == FormaPago.CRIPTO ? "criptomonedas" : "Mercado Pago";
    }

    private void reintegrarPago(Pedido pedido) {
        DetalleMercadoPago detalle = pedido.getDetalleMercadoPago();
        if (detalle == null || detalle.getId_Pago() == null) {
            throw new IllegalStateException("No se encontró el pago de Mercado Pago del pedido #" + pedido.getId()
                + " para reintegrarlo; probá \"Verificar pago\" primero.");
        }
        mercadoPagoPagos.reintegrar(detalle.getId_Pago());
        pedido.setEstadoPago(EstadoPago.REINTEGRADO);
    }

    private void validarTransicion(Estado desde, Estado hacia) {
        if (!TRANSICIONES_VALIDAS.getOrDefault(desde, Set.of()).contains(hacia)) {
            throw new IllegalStateException("No se puede pasar de " + desde + " a " + hacia);
        }
    }

    private void aplicarCambioEstado(Pedido pedido, Estado nuevoEstado) {
        aplicarCambioEstado(pedido, nuevoEstado, usuarioActual());
    }

    private void aplicarCambioEstado(Pedido pedido, Estado nuevoEstado, String autor) {
        Estado estadoAnterior = pedido.getEstado();
        if (estadoAnterior != nuevoEstado) {
            pedido.registrarEstado(nuevoEstado, autor);
        }

        if (nuevoEstado == Estado.EN_PROCESO && estadoAnterior == Estado.PENDIENTE) {
            // cuando el cajero lo acepta recien ahi se descuenta el stock
            pedido.confirmarStock();
            pedido.setHoraEstimadaFinalizacion(tiempoEstimadoPedido.calcular(pedido, LocalTime.now()));
        }

        if (nuevoEstado == Estado.CANCELADO && estadoAnterior != Estado.CANCELADO) {
            // si se cancela se devuelve lo que estaba reservado
            pedido.liberarStock();
            pedido.setAvisoCancelacionPendiente(true);
        }

        if (nuevoEstado == Estado.DEMORADO) {
            pedido.demorar();
        }

        pedido.setEstado(nuevoEstado);

        facturarSiCorresponde(pedido);
    }

    // la factura sale cuando esta entregado y pagado (puede pasar en cualquier orden)
    private void facturarSiCorresponde(Pedido pedido) {
        if (pedido.getEstado() == Estado.ENTREGADO
                && pedido.getEstadoPago() == EstadoPago.PAGADO
                && !facturaRepository.existsByPedidoId(pedido.getId())) {
            facturaService.generarFacturaDesdePedido(pedido.getId());
        }
    }

    // Método para confirmar cobro efectivo
    @Override
    @Transactional
    public PedidoFullResponse confirmarCobroEfectivo(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));

        if (pedido.getFormaPago() != FormaPago.EFECTIVO) {
            throw new IllegalStateException("Este pedido no se paga en efectivo; su pago lo confirma Mercado Pago.");
        }
        if (pedido.getEstado() == Estado.CANCELADO) {
            throw new IllegalStateException("El pedido está cancelado.");
        }
        if (pedido.getEstadoPago() == EstadoPago.PAGADO) {
            throw new IllegalStateException("El pedido ya fue marcado como cobrado.");
        }

        pedido.setEstadoPago(EstadoPago.PAGADO);
        facturarSiCorresponde(pedido);

        return pedidoMapper.toFullResponse(pedidoRepository.save(pedido));
    }

    // Método para listar disponibles para envio
    @Override
    @Transactional(readOnly = true)
    public List<PedidoEntregaResponse> listarDisponiblesParaEnvio() {
        List<Pedido> pedidos = pedidoRepository.findDisponiblesParaEnvio(Estado.PREPARADO, TipoEnvio.DELIVERY);
        return pedidoMapper.toEntregaResponseList(pedidos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoEntregaResponse> misEntregas(Long repartidorId) {
        List<Pedido> pedidos = pedidoRepository.findByRepartidorIdOrderByFechaPedidoDesc(repartidorId).stream()
                .filter(pedido -> pedido.getEstado() == Estado.EN_CAMINO)
                .toList();
        return pedidoMapper.toEntregaResponseList(pedidos);
    }

    // Método para tomar pedido
    @Override
    @Transactional
    public PedidoFullResponse tomarPedido(Long pedidoId, Long repartidorId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));

        if (pedido.getTipoEnvio() != TipoEnvio.DELIVERY) {
            throw new IllegalStateException("Este pedido no es de envío a domicilio");
        }
        if (pedido.getEstado() != Estado.PREPARADO) {
            throw new IllegalStateException("El pedido todavía no está listo para repartir (estado actual: " + pedido.getEstado() + ")");
        }
        if (pedido.getRepartidor() != null) {
            throw new IllegalStateException("El pedido ya fue tomado por otro repartidor");
        }

        Empleado repartidor = empleadoRepository.findById(repartidorId)
            .orElseThrow(() -> new EntityNotFoundException("Repartidor no encontrado"));

        pedido.setRepartidor(repartidor);
        aplicarCambioEstado(pedido, Estado.EN_CAMINO);

        return pedidoMapper.toFullResponse(pedidoRepository.save(pedido));
    }

    // Método para marcar entregado
    @Override
    @Transactional
    public PedidoFullResponse marcarEntregado(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));

        if (pedido.getEstado() != Estado.EN_CAMINO) {
            throw new IllegalStateException("El pedido no está en camino (estado actual: " + pedido.getEstado() + ")");
        }

        aplicarCambioEstado(pedido, Estado.ENTREGADO);

        return pedidoMapper.toFullResponse(pedidoRepository.save(pedido));
    }

    // Método para listar para cocina
    @Override
    @Transactional(readOnly = true)
    public List<PedidoCocinaResponse> listarParaCocina() {
        List<Estado> estadosCocina = List.of(
            Estado.EN_PROCESO,
            Estado.DEMORADO
        );
        List<Pedido> pedidos = pedidoRepository.findByEstadoInOrderByHoraEstimadaFinalizacionAsc(estadosCocina);
        return pedidoMapper.toCocinaResponseList(pedidos);
    }

    // Método para listar pendientes
    @Override
    @Transactional(readOnly = true)
    public List<PedidoCajaResponse> listarPendientes() {
        List<Pedido> pedidos = pedidoRepository.findByEstadoInOrderByHoraEstimadaFinalizacionAsc(List.of(Estado.PENDIENTE));
        return pedidoMapper.toCajaResponseList(pedidos);
    }

    // Método para listar para entregar en local
    @Override
    @Transactional(readOnly = true)
    public List<PedidoCajaResponse> listarParaEntregarEnLocal() {
        List<Pedido> pedidos = pedidoRepository.findByEstadoAndTipoEnvioOrderByHoraEstimadaFinalizacionAsc(
                Estado.PREPARADO, TipoEnvio.TAKE_AWAY);
        return pedidoMapper.toCajaResponseList(pedidos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoBaseResponse> historialCliente(Long clienteId) {
        List<Pedido> pedidos = pedidoRepository.findByClienteIdOrderByFechaPedidoDesc(clienteId);
        return pedidoMapper.toBaseResponseList(pedidos);
    }

    // Método para marcar aviso cancelacion visto
    @Override
    @Transactional
    public void marcarAvisoCancelacionVisto(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));
        pedido.setAvisoCancelacionPendiente(false);
    }

    // Método para crear preferencia pago
    @Override
    @Transactional
    public PreferenciaPagoResponse crearPreferenciaPago(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado"));

        if (pedido.getFormaPago() != FormaPago.MERCADO_PAGO) {
            throw new IllegalStateException("El pedido no está configurado con forma de pago Mercado Pago");
        }
        if (pedido.getEstadoPago() == EstadoPago.PAGADO) {
            throw new IllegalStateException("El pedido ya fue pagado");
        }

        PreferenceItemRequest item = PreferenceItemRequest.builder()
                .id(pedido.getId().toString())
                .title("Pedido #" + pedido.getId() + " - El Buen Sabor")
                .quantity(1)
                .currencyId("ARS")
                .unitPrice(pedido.getTotal())
                .build();

        PreferenceRequest preferenceRequest = PreferenceRequest.builder()
                .items(List.of(item))
                .payer(PreferencePayerRequest.builder()
                        .email(pedido.getCliente().getEmail())
                        .name(pedido.getCliente().getNombre())
                        .surname(pedido.getCliente().getApellido())
                        .build())
                .externalReference(pedido.getId().toString())
                .backUrls(PreferenceBackUrlsRequest.builder()
                        .success(backUrlSuccess)
                        .pending(backUrlPending)
                        .failure(backUrlFailure)
                        .build())
                .build();

        Preference preference;
        try {
            preference = new PreferenceClient().create(preferenceRequest);
        } catch (MPApiException e) {
            throw new IllegalStateException("No se pudo crear la preferencia de pago en Mercado Pago: "
                    + e.getApiResponse().getContent(), e);
        } catch (MPException e) {
            throw new IllegalStateException("No se pudo crear la preferencia de pago en Mercado Pago: " + e.getMessage(), e);
        }

        DetalleMercadoPago detalle = pedido.getDetalleMercadoPago();
        if (detalle == null) {
            detalle = new DetalleMercadoPago();
        }
        detalle.setIdPreferencia(preference.getId());
        detalle.setId_Orden(pedido.getId().intValue());
        pedido.setDetalleMercadoPago(detalle);
        pedidoRepository.save(pedido);

        return new PreferenciaPagoResponse(preference.getId(), preference.getInitPoint(), preference.getSandboxInitPoint());
    }

    // Método para procesar notificacion pago
    @Override
    @Transactional
    public void procesarNotificacionPago(Long paymentId) {
        Payment payment = mercadoPagoPagos.obtener(paymentId);

        if (payment.getExternalReference() == null) {
            throw new EntityNotFoundException("El pago " + paymentId + " no tiene external_reference (no se puede vincular a un pedido)");
        }

        Long pedidoId = Long.valueOf(payment.getExternalReference());
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));

        aplicarPago(pedido, payment);
    }

    // Método para verificar pago
    @Override
    @Transactional
    public VerificacionPagoResponse verificarPago(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));
        if (pedido.getFormaPago() == FormaPago.CRIPTO) {
            return verificarPagoCripto(pedido);
        }
        if (pedido.getFormaPago() != FormaPago.MERCADO_PAGO) {
            throw new IllegalStateException("El pedido #" + pedidoId + " no se paga con Mercado Pago");
        }

        List<Payment> pagos = mercadoPagoPagos.buscarPorPedido(pedidoId);
        Payment elegido = pagos.stream()
                .filter(p -> "approved".equals(p.getStatus()))
                .findFirst()
                .orElseGet(() -> pagos.stream()
                        .filter(p -> p.getDateCreated() != null)
                        .max(java.util.Comparator.comparing(Payment::getDateCreated))
                        .orElse(pagos.isEmpty() ? null : pagos.get(0)));

        if (elegido == null) {
            return new VerificacionPagoResponse(pedidoId, pedido.getEstadoPago(), false);
        }
        aplicarPago(pedido, elegido);
        return new VerificacionPagoResponse(pedidoId, pedido.getEstadoPago(), true);
    }

    private void aplicarPago(Pedido pedido, Payment payment) {
        if (pedido.getEstadoPago() == EstadoPago.REINTEGRADO) {
            return;
        }

        DetalleMercadoPago registrado = pedido.getDetalleMercadoPago();
        // si ya esta pagado ignoro otros pagos del mismo pedido (el cliente puede pagar dos veces)
        if (pedido.getEstadoPago() == EstadoPago.PAGADO
                && registrado != null && registrado.getId_Pago() != null
                && !registrado.getId_Pago().equals(payment.getId())) {
            return;
        }

        pedido.setEstadoPago(mapearEstadoPago(payment.getStatus()));

        DetalleMercadoPago detalle = pedido.getDetalleMercadoPago();
        if (detalle == null) {
            detalle = new DetalleMercadoPago();
            detalle.setId_Orden(pedido.getId().intValue());
        }
        detalle.setId_Pago(payment.getId());
        detalle.setTipoPago(payment.getPaymentTypeId());
        pedido.setDetalleMercadoPago(detalle);

        if (pedido.getEstadoPago() == EstadoPago.PAGADO && pedido.getEstado() == Estado.CANCELADO
                && !Boolean.TRUE.equals(pedido.getReintegroPendiente())) {
            reintegrarPago(pedido);
        }

        if (pedido.getEstadoPago() == EstadoPago.REINTEGRADO) {
            pedido.setReintegroPendiente(false);
        }

        if ((pedido.getEstadoPago() == EstadoPago.RECHAZADO || pedido.getEstadoPago() == EstadoPago.REINTEGRADO)
                && pedido.getEstado() != Estado.CANCELADO
                && pedido.getEstado() != Estado.ENTREGADO) {
            aplicarCambioEstado(pedido, Estado.CANCELADO, SISTEMA);
        }

        pedidoRepository.save(pedido);
    }

    private EstadoPago mapearEstadoPago(String estadoMercadoPago) {
        if (estadoMercadoPago == null) {
            return EstadoPago.PENDIENTE;
        }
        return switch (estadoMercadoPago) {
            case "approved" -> EstadoPago.PAGADO;
            case "pending", "in_process", "authorized" -> EstadoPago.PENDIENTE;
            case "refunded" -> EstadoPago.REINTEGRADO;
            default -> EstadoPago.RECHAZADO;
        };
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
