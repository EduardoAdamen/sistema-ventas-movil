// =================================================================================================
// ClienteServiceImpl.java - VERSIÓN FINAL CORREGIDA PARA SISTEMA OMNICANAL
// Este servicio maneja EXCLUSIVAMENTE clientes ONLINE
// Los clientes POS se gestionan en ClientePosServiceImpl
// =================================================================================================

package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceConflictException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.mapper.PedidoMapper;
import com.eduardo.ecommerce.model.dto.*;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.entity.OrderChannel;
import com.eduardo.ecommerce.model.entity.Pedido;
import com.eduardo.ecommerce.model.entity.Usuario;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.PedidoRepository;
import com.eduardo.ecommerce.repository.UsuarioRepository;
import com.eduardo.ecommerce.service.IClienteService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true) // ✅ Por defecto, todos los métodos son de solo lectura
public class ClienteServiceImpl implements IClienteService {

    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;

    public ClienteServiceImpl(ClienteRepository clienteRepository,
                              UsuarioRepository usuarioRepository,
                              PedidoRepository pedidoRepository,
                              PasswordEncoder passwordEncoder) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ====================================================================
    // 1. ACTIVAR / DESACTIVAR USUARIO ASOCIADO (SOLO ONLINE)
    // ====================================================================

    @Override
    @Transactional
    public ClienteDto toggleStatus(Integer id, boolean enable) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));

        // ✅ VALIDACIÓN: Solo permitir para clientes ONLINE
        if (cliente.getRegistrationChannel() != OrderChannel.ONLINE) {
            throw new BadRequestException("Esta operación solo está disponible para clientes ONLINE");
        }

        Usuario usuario = cliente.getUsuario();
        if (usuario == null) {
            throw new BadRequestException("El cliente no tiene un usuario asociado.");
        }

        usuario.setEnabled(enable);
        clienteRepository.save(cliente);

        List<Integer> ids = Collections.singletonList(cliente.getId());
        Map<Integer, ClienteRepository.ClienteStatsProjection> statsMap =
                clienteRepository.findStatsByClienteIds(ids)
                        .stream()
                        .collect(Collectors.toMap(ClienteRepository.ClienteStatsProjection::getClienteId, s -> s));

        return mapToDtoShallow(cliente, statsMap.get(cliente.getId()));
    }

    // ====================================================================
    // 3. LISTADO CON FILTROS (SOLO CLIENTES ONLINE)
    // ====================================================================

    @Override
    @Transactional(readOnly = true)
    public Page<ClienteDto> listAll(Pageable pageable, String searchTerm, String channel, String filter) {

        // ✅ FORZAR CANAL ONLINE - Ignoramos el parámetro channel
        // Este servicio solo maneja clientes ONLINE

        // Parsear filtros de fecha y compras
        Date from = null;
        Date to = null;
        Boolean conCompras = null;
        Boolean sinCompras = null;

        if (filter != null && !filter.isBlank()) {
            String f = filter.trim().toUpperCase();
            LocalDate now = LocalDate.now(ZoneId.systemDefault());
            ZoneId zoneId = ZoneId.systemDefault();

            switch (f) {
                case "HOY", "TODAY", "TODAY_ONLY", "TODAY_FILTER" -> {
                    from = Date.from(now.atStartOfDay(zoneId).toInstant());
                    to = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());
                }
                case "SEMANA", "WEEK" -> {
                    from = Date.from(now.minusDays(7).atStartOfDay(zoneId).toInstant());
                    to = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());
                }
                case "MES", "MONTH" -> {
                    from = Date.from(now.minusMonths(1).atStartOfDay(zoneId).toInstant());
                    to = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());
                }
                case "CON_COMPRAS" -> conCompras = true;
                case "SIN_COMPRAS" -> sinCompras = true;
            }
        }

        final Date finalFrom = from;
        final Date finalTo = to;
        final Boolean finalConCompras = conCompras;
        final Boolean finalSinCompras = sinCompras;

        Specification<Cliente> spec = (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();

            // 1. MUEVE EL JOIN FUERA DEL IF
            // Siempre necesitamos la tabla 'usuario' para obtener el email y el estado.
            var usuarioJoin = root.join("usuario", jakarta.persistence.criteria.JoinType.LEFT);

            // 2. Agrega el filtro de canal
            predicates.add(cb.equal(root.get("registrationChannel"), OrderChannel.ONLINE));

            // 3. Usa el 'usuarioJoin' (que ya existe) dentro del if
            if (searchTerm != null && !searchTerm.isBlank()) {
                String searchPattern = "%" + searchTerm.toLowerCase() + "%";
                // Ya no necesitas crear el join aquí
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), searchPattern),
                        cb.like(cb.lower(root.get("apellido")), searchPattern),
                        cb.like(cb.lower(usuarioJoin.get("email")), searchPattern)
                ));
            }

            // ... (el resto de tus predicates para fechas y compras están bien) ...
            if (finalFrom != null && finalTo != null) {
                predicates.add(cb.between(root.get("fechaRegistro"), finalFrom, finalTo));
            }
            if (Boolean.TRUE.equals(finalConCompras)) {
                predicates.add(cb.isNotEmpty(root.get("pedidos")));
            }
            if (Boolean.TRUE.equals(finalSinCompras)) {
                predicates.add(cb.isEmpty(root.get("pedidos")));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };


        // Ejecutar consulta
        Page<Cliente> clientesPage = clienteRepository.findAll(spec, pageable);

        // Obtener estadísticas
        List<Integer> ids = clientesPage.getContent().stream()
                .map(Cliente::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Map<Integer, ClienteRepository.ClienteStatsProjection> statsMap = new HashMap<>();
        if (!ids.isEmpty()) {
            clienteRepository.findStatsByClienteIds(ids)
                    .forEach(s -> statsMap.put(s.getClienteId(), s));
        }

        return clientesPage.map(cliente -> mapToDtoShallow(cliente, statsMap.get(cliente.getId())));
    }

    // ====================================================================
    // 4. MÉTODOS DE BÚSQUEDA / DETALLE (SOLO ONLINE)
    // ====================================================================

    // ✅ ALTO-002 FIX: Usar query optimizada con EntityGraph para evitar N+1
    @Transactional(readOnly = true)
    @Override
    public ClienteDto findById(Integer id) {
        // Usar método optimizado que carga relaciones de una vez
        Cliente cliente = clienteRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));

        // ✅ VALIDACIÓN: Solo clientes ONLINE
        if (cliente.getRegistrationChannel() != OrderChannel.ONLINE) {
            throw new BadRequestException("El cliente solicitado no es de tipo ONLINE");
        }

        List<ClienteRepository.ClienteStatsProjection> statsList =
                clienteRepository.findStatsByClienteIds(Collections.singletonList(id));
        ClienteRepository.ClienteStatsProjection stats = statsList.isEmpty() ? null : statsList.get(0);
        return mapToDtoShallow(cliente, stats);
    }

    // ✅ ALTO-002 FIX: Optimizar carga de detalles con EntityGraph
    @Transactional(readOnly = true)
    @Override
    public ClienteDetalleDto findDetalleById(Integer id) {
        // ✅ Usar método optimizado que evita N+1 queries
        Cliente cliente = clienteRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));

        // Validar que sea ONLINE
        if (cliente.getRegistrationChannel() != OrderChannel.ONLINE) {
            throw new BadRequestException("El cliente solicitado no es de tipo ONLINE");
        }

        // Estadísticas (optimizadas con projection)
        List<ClienteRepository.ClienteStatsProjection> statsList =
                clienteRepository.findStatsByClienteIds(Collections.singletonList(id));
        ClienteRepository.ClienteStatsProjection stats = statsList.isEmpty() ? null : statsList.get(0);

        Long totalCompras = stats != null ? Optional.ofNullable(stats.getTotalCompras()).orElse(0L)
                : clienteRepository.countPedidosByClienteId(id);
        Double montoTotal = stats != null ? Optional.ofNullable(stats.getMontoTotal()).orElse(0.0)
                : Optional.ofNullable(clienteRepository.sumTotalByClienteId(id)).orElse(0.0);
        Date ultimaCompra = stats != null ? stats.getUltimaCompra()
                : clienteRepository.findUltimaCompraByClienteId(id);
        String estadoUltimoPedido = stats != null ? stats.getEstadoUltimoPedido()
                : clienteRepository.findEstadoUltimoPedidoByClienteId(id);
        if (estadoUltimoPedido == null) estadoUltimoPedido = "N/A";

        // Obtener pedidos
        List<Pedido> pedidosRecientes = cliente.getPedidos() == null ? Collections.emptyList()
                : cliente.getPedidos().stream()
                .sorted(Comparator.comparing(Pedido::getFechaCreacion).reversed())
                .limit(10)
                .collect(Collectors.toList());

        if (pedidosRecientes.isEmpty()) {
            pedidosRecientes = pedidoRepository
                    .findTop10ByClienteIdOrderByFechaCreacionDesc(id, PageRequest.of(0, 10));
        }

        List<PedidoResumenDto> historialPedidos = pedidosRecientes.stream()
                .map(PedidoMapper::toResumenDto)
                .collect(Collectors.toList());

        // Construir DTO
        return ClienteDetalleDto.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .telefono(cliente.getTelefono())
                .email(cliente.getUsuario() != null ? cliente.getUsuario().getEmail() : null)
                .fechaRegistro(cliente.getFechaRegistro())
                .registrationChannel(cliente.getRegistrationChannel().toString())
                .enabled(cliente.getUsuario() != null && Boolean.TRUE.equals(cliente.getUsuario().getEnabled()))
                .totalCompras(totalCompras)
                .montoTotalGastado(montoTotal)
                .ultimaCompra(ultimaCompra)
                .estadoUltimoPedido(estadoUltimoPedido)
                .historialPedidos(historialPedidos)
                .build();
    }

    @Transactional(readOnly = true)
    @Override
    public ClienteDetalleDto obtenerDetalleCliente(Integer clienteId) {
        return findDetalleById(clienteId);
    }

    // ✅ ALTO-002 FIX: Método optimizado para entidad con relaciones
    @Transactional(readOnly = true)
    @Override
    public Cliente findEntityById(Integer id) {
        // Usar método optimizado cuando se necesite acceso a relaciones
        return clienteRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));
    }

    // ====================================================================
    // 5. MÉTODOS DE PERSISTENCIA (SOLO ONLINE)
    // ====================================================================

    @Transactional
    @Override
    public ClienteDto save(ClienteDto clienteDto) {
        if (clienteDto.getId() == null) {
            throw new BadRequestException("El ID del cliente es requerido para la actualización.");
        }

        Cliente cliente = findEntityById(clienteDto.getId());

        // ✅ VALIDACIÓN: Solo actualizar clientes ONLINE
        if (cliente.getRegistrationChannel() != OrderChannel.ONLINE) {
            throw new BadRequestException("Solo se pueden actualizar clientes ONLINE mediante este servicio");
        }

        cliente.setNombre(clienteDto.getNombre());
        cliente.setApellido(clienteDto.getApellido());
        cliente.setTelefono(clienteDto.getTelefono());

        Cliente clienteGuardado = clienteRepository.save(cliente);

        List<ClienteRepository.ClienteStatsProjection> statsList =
                clienteRepository.findStatsByClienteIds(Collections.singletonList(clienteGuardado.getId()));
        ClienteRepository.ClienteStatsProjection stats = statsList.isEmpty() ? null : statsList.get(0);

        return mapToDtoShallow(clienteGuardado, stats);
    }

    @Transactional
    @Override
    public Cliente save(Cliente cliente) {
        return clienteRepository.save(cliente);
    }

    @Transactional
    @Override
    public void delete(Cliente cliente) {
        if (!clienteRepository.existsById(cliente.getId())) {
            throw new ResourceNotFoundException("cliente", "id", cliente.getId());
        }

        // ✅ VALIDACIÓN: Solo eliminar clientes ONLINE
        if (cliente.getRegistrationChannel() != OrderChannel.ONLINE) {
            throw new BadRequestException("Solo se pueden eliminar clientes ONLINE mediante este servicio");
        }

        boolean tienePedidos = pedidoRepository.existsByClienteId(cliente.getId());
        if (tienePedidos) {
            throw new ResourceConflictException(
                    "El cliente no puede ser eliminado porque tiene compras activas o pedidos registrados."
            );
        }

        clienteRepository.delete(cliente);
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existsById(Integer id) {
        return clienteRepository.existsById(id);
    }

    // ====================================================================
    // 6. MÉTODOS PRIVADOS DE MAPEO
    // ====================================================================

    private ClienteDto mapToDtoShallow(Cliente cliente, ClienteRepository.ClienteStatsProjection stats) {
        Long totalCompras = stats != null ?
                Optional.ofNullable(stats.getTotalCompras()).orElse(0L) : 0L;
        Double montoTotal = stats != null ?
                Optional.ofNullable(stats.getMontoTotal()).orElse(0.0) : 0.0;
        Date ultimaCompra = stats != null ? stats.getUltimaCompra() : null;

        String estadoUltimoPedido = stats != null ? stats.getEstadoUltimoPedido() : null;

        if (estadoUltimoPedido == null && cliente.getId() != null) {
            estadoUltimoPedido = clienteRepository.findEstadoUltimoPedidoByClienteId(cliente.getId());
        }

        if (estadoUltimoPedido == null) {
            estadoUltimoPedido = "N/A";
        }

        boolean enabledValue = cliente.getUsuario() != null &&
                Boolean.TRUE.equals(cliente.getUsuario().getEnabled());

        return ClienteDto.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .telefono(cliente.getTelefono())
                .usuarioId(cliente.getUsuario() != null ? cliente.getUsuario().getId() : null)
                .email(cliente.getUsuario() != null ? cliente.getUsuario().getEmail() : null)
                .fechaRegistro(cliente.getFechaRegistro())
                .registrationChannel(cliente.getRegistrationChannel().toString())
                .totalCompras(totalCompras)
                .montoTotalGastado(montoTotal)
                .ultimaCompra(ultimaCompra)
                .estadoUltimoPedido(estadoUltimoPedido)
                .enabled(enabledValue)
                .build();
    }

    // ====================================================================
    // 7. ESTADÍSTICAS DEL DASHBOARD (SOLO ONLINE)
    // ====================================================================
    // 2. IMPLEMENTAR EL NUEVO MÉTODO DE LA INTERFAZ
    @Override
    @Transactional(readOnly = true)
    public ClienteOnlineStatsSummaryDto getOnlineStatsSummary() {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        ZoneId zoneId = ZoneId.systemDefault();

        // Definir rangos de fechas
        Date todayStart = Date.from(now.atStartOfDay(zoneId).toInstant());
        Date todayEnd = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());

        Date weekStart = Date.from(now.minusDays(7).atStartOfDay(zoneId).toInstant());
        Date monthStart = Date.from(now.minusMonths(1).atStartOfDay(zoneId).toInstant());

        // ✅ SOLO CONTAR CLIENTES ONLINE (Lógica que ya tenías)
        long totalHoy = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                OrderChannel.ONLINE, todayStart, todayEnd);
        long totalSemana = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                OrderChannel.ONLINE, weekStart, todayEnd);
        long totalMes = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                OrderChannel.ONLINE, monthStart, todayEnd);

        long totalOnline = clienteRepository.countByRegistrationChannel(OrderChannel.ONLINE);

        // Devolver el DTO con los nombres que el frontend espera
        return ClienteOnlineStatsSummaryDto.builder()
                .clientesOnlineHoy(totalHoy)
                .clientesOnlineSemana(totalSemana)
                .clientesOnlineMes(totalMes)
                .totalClientesOnline(totalOnline)
                .build();
    }
    @Override
    @Transactional(readOnly = true)
    public ClienteStatsSummaryDto getStatsSummary() {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        ZoneId zoneId = ZoneId.systemDefault();

        // Definir rangos de fechas
        Date todayStart = Date.from(now.atStartOfDay(zoneId).toInstant());
        Date todayEnd = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());

        Date weekStart = Date.from(now.minusDays(7).atStartOfDay(zoneId).toInstant());
        Date monthStart = Date.from(now.minusMonths(1).atStartOfDay(zoneId).toInstant());

        // ✅ SOLO CONTAR CLIENTES ONLINE
        long totalHoy = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                OrderChannel.ONLINE, todayStart, todayEnd);
        long totalSemana = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                OrderChannel.ONLINE, weekStart, todayEnd);
        long totalMes = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                OrderChannel.ONLINE, monthStart, todayEnd);

        long totalOnline = clienteRepository.countByRegistrationChannel(OrderChannel.ONLINE);

        // Nota: totalPos se mantiene para compatibilidad con DTOs existentes
        long totalPos = clienteRepository.countByRegistrationChannel(OrderChannel.POS);

        return ClienteStatsSummaryDto.builder()
                .totalHoy(totalHoy)
                .totalSemana(totalSemana)
                .totalMes(totalMes)
                .totalOnline(totalOnline)
                .totalPos(totalPos) // Mantener para compatibilidad
                .build();
    }
}