package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.ResourceConflictException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.mapper.PedidoMapper;
import com.eduardo.ecommerce.model.dto.*;
import com.eduardo.ecommerce.model.entity.*;
import com.eduardo.ecommerce.repository.*;
import com.eduardo.ecommerce.service.IClientePosService;
import com.eduardo.ecommerce.specification.ClienteSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementación del servicio de clientes POS.
 * Utiliza JPA Specifications para filtrado eficiente y escalable.
 */
@Service
@Transactional(readOnly = true) // ✅ Por defecto, todos los métodos son de solo lectura
public class ClientePosServiceImpl implements IClientePosService {

    private final ClienteRepository clienteRepository;
    private final ClientePosInfoRepository posInfoRepository;
    private final PedidoRepository pedidoRepository;
    private final CategoriaClienteRepository categoriaRepository;

    public ClientePosServiceImpl(ClienteRepository clienteRepository,
                                 ClientePosInfoRepository posInfoRepository,
                                 PedidoRepository pedidoRepository,
                                 CategoriaClienteRepository categoriaRepository) {
        this.clienteRepository = clienteRepository;
        this.posInfoRepository = posInfoRepository;
        this.pedidoRepository = pedidoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    // ====================================================================
    // 1. REGISTRO
    // ====================================================================
    @Override
    @Transactional
    public ClientePosDto registerPosClient(ClientePosRegistrationDto dto, String creadoPor) {
        Cliente cliente = Cliente.builder()
                .nombre(dto.getNombre())
                .apellido(dto.getApellido())
                .telefono(dto.getTelefono())
                .registrationChannel(OrderChannel.POS)
                .activo(true)
                .usuario(null)
                .creadoPor(creadoPor)
                .build();

        Cliente clienteGuardado = clienteRepository.save(cliente);

        CategoriaCliente categoria = null;
        if (dto.getCategoriaId() != null) {
            categoria = categoriaRepository.findById(dto.getCategoriaId()).orElse(null);
        }

        ClientePosInfo posInfo = ClientePosInfo.builder()
                .cliente(clienteGuardado)
                .rfc(dto.getRfc())
                .razonSocial(dto.getRazonSocial())
                .regimenFiscal(dto.getRegimenFiscal())
                .codigoPostal(dto.getCodigoPostal())
                .direccionFiscal(dto.getDireccionFiscal())
                .usoCfdi(dto.getUsoCfdi())
                .emailFacturacion(dto.getEmailFacturacion())
                .notas(dto.getNotas())
                .vendedorAsignado(dto.getVendedorAsignado())
                .esFrecuente(dto.getEsFrecuente())
                .descuentoPreferencial(dto.getDescuentoPreferencial() != null
                        ? BigDecimal.valueOf(dto.getDescuentoPreferencial())
                        : BigDecimal.ZERO)
                .categoria(categoria)
                .build();

        posInfoRepository.save(posInfo);
        clienteGuardado.setPosInfo(posInfo);

        return mapToDto(clienteGuardado);
    }

    // ====================================================================
    // 2. LISTADO CON FILTROS USANDO SPECIFICATIONS
    // ====================================================================
    @Override
    @Transactional(readOnly = true)
    public Page<ClientePosDto> listAllPos(
            Pageable pageable,
            String searchTerm,
            String dateFilter,
            Integer categoriaId,
            Boolean activo,
            Boolean esFrecuente,
            Boolean tieneDatosFiscales
    ) {
        // Procesar rango de fechas
        Date[] dateRange = dateFilter != null ? getDateRange(dateFilter) : new Date[]{null, null};

        // Construir especificación usando el builder pattern
        Specification<Cliente> spec = ClienteSpecifications.posBuilder()
                .withSearchTerm(searchTerm)
                .withCategoria(categoriaId)
                .withActivo(activo)
                .withFrecuente(esFrecuente)
                .withDatosFiscales(tieneDatosFiscales)
                .withDateRange(dateRange[0], dateRange[1])
                .build();

        // Ejecutar query con especificación
        Page<Cliente> clientesPage = clienteRepository.findAll(spec, pageable);

        // Mapear a DTOs con estadísticas
        return mapPageToDto(clientesPage);
    }

    /**
     * Obtener rango de fechas según filtro
     */
    private Date[] getDateRange(String filter) {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        ZoneId zoneId = ZoneId.systemDefault();
        Date from;
        Date to = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());

        switch (filter.toUpperCase()) {
            case "HOY", "TODAY" -> from = Date.from(now.atStartOfDay(zoneId).toInstant());
            case "SEMANA", "WEEK" -> from = Date.from(now.minusDays(7).atStartOfDay(zoneId).toInstant());
            case "MES", "MONTH" -> from = Date.from(now.minusMonths(1).atStartOfDay(zoneId).toInstant());
            default -> { return new Date[]{null, null}; }
        }

        return new Date[]{from, to};
    }

    /**
     * Mapear página de entidades a DTOs con estadísticas
     * Optimizado para evitar N+1 queries
     */
    private Page<ClientePosDto> mapPageToDto(Page<Cliente> clientesPage) {
        if (clientesPage.isEmpty()) {
            return Page.empty(clientesPage.getPageable());
        }

        // Extraer IDs de todos los clientes
        List<Integer> ids = clientesPage.getContent().stream()
                .map(Cliente::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        // Cargar estadísticas en batch (una sola query)
        Map<Integer, ClienteRepository.ClienteStatsProjection> statsMap = new HashMap<>();
        if (!ids.isEmpty()) {
            clienteRepository.findStatsByClienteIds(ids)
                    .forEach(s -> statsMap.put(s.getClienteId(), s));
        }

        // Mapear cada cliente con sus estadísticas
        return clientesPage.map(cliente -> mapToDto(cliente, statsMap.get(cliente.getId())));
    }

    // ====================================================================
    // ✅ ALTO-002 FIX: Optimizar carga de detalles POS con EntityGraph
    @Override
    @Transactional(readOnly = true)
    public ClientePosDetalleDto findPosDetalleById(Integer id) {
        // ✅ Usar método optimizado que evita N+1 queries
        Cliente cliente = clienteRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));

        // Validar que sea POS
        if (cliente.getRegistrationChannel() != OrderChannel.POS) {
            throw new ResourceNotFoundException("cliente POS", "id", id);
        }

        // Obtener estadísticas (optimizadas con projection)
        List<ClienteRepository.ClienteStatsProjection> statsList =
                clienteRepository.findStatsByClienteIds(Collections.singletonList(id));
        ClienteRepository.ClienteStatsProjection stats = statsList.isEmpty() ? null : statsList.get(0);

        Long totalCompras = stats != null ? Optional.ofNullable(stats.getTotalCompras()).orElse(0L) : 0L;
        Double montoTotal = stats != null ? Optional.ofNullable(stats.getMontoTotal()).orElse(0.0) : 0.0;
        Date ultimaCompra = stats != null ? stats.getUltimaCompra() : null;
        String estadoUltimoPedido = stats != null ? stats.getEstadoUltimoPedido() : "N/A";
        Double ticketPromedio = totalCompras > 0 ? montoTotal / totalCompras : 0.0;

        // ✅ OPTIMIZADO: Los pedidos ya están cargados con @BatchSize, no hay N+1
        // Historial de pedidos (limitado a 10 más recientes)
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

        ClientePosInfo posInfo = cliente.getPosInfo();
        CategoriaClienteDto categoriaDto = null;
        if (posInfo != null && posInfo.getCategoria() != null) {
            categoriaDto = mapCategoriaToDto(posInfo.getCategoria());
        }

        return ClientePosDetalleDto.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .telefono(cliente.getTelefono())
                .fechaRegistro(cliente.getFechaRegistro())
                .activo(cliente.getActivo())
                .rfc(posInfo != null ? posInfo.getRfc() : null)
                .razonSocial(posInfo != null ? posInfo.getRazonSocial() : null)
                .regimenFiscal(posInfo != null ? posInfo.getRegimenFiscal() : null)
                .codigoPostal(posInfo != null ? posInfo.getCodigoPostal() : null)
                .direccionFiscal(posInfo != null ? posInfo.getDireccionFiscal() : null)
                .usoCfdi(posInfo != null ? posInfo.getUsoCfdi() : null)
                .emailFacturacion(posInfo != null ? posInfo.getEmailFacturacion() : null)
                .notas(posInfo != null ? posInfo.getNotas() : null)
                .vendedorAsignado(posInfo != null ? posInfo.getVendedorAsignado() : null)
                .esFrecuente(posInfo != null ? posInfo.getEsFrecuente() : false)
                .descuentoPreferencial(posInfo != null && posInfo.getDescuentoPreferencial() != null
                        ? posInfo.getDescuentoPreferencial().doubleValue() : 0.0)
                .categoria(categoriaDto)
                .totalCompras(totalCompras)
                .montoTotalGastado(montoTotal)
                .ultimaCompra(ultimaCompra)
                .estadoUltimoPedido(estadoUltimoPedido)
                .ticketPromedio(ticketPromedio)
                .historialPedidos(historialPedidos)
                .creadoPor(cliente.getCreadoPor())
                .actualizadoPor(cliente.getActualizadoPor())
                .fechaActualizacion(cliente.getFechaActualizacion())
                .build();
    }

    // ====================================================================
    // 4. ACTUALIZACIÓN
    // ====================================================================
    @Override
    @Transactional
    public ClientePosDto updatePosClient(Integer id, ClientePosUpdateDto dto, String actualizadoPor) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));

        cliente.setNombre(dto.getNombre());
        cliente.setApellido(dto.getApellido());
        cliente.setTelefono(dto.getTelefono());
        cliente.setActualizadoPor(actualizadoPor);
        if (dto.getActivo() != null) cliente.setActivo(dto.getActivo());

        ClientePosInfo posInfo = cliente.getPosInfo();
        if (posInfo == null) {
            posInfo = ClientePosInfo.builder().cliente(cliente).build();
        }

        posInfo.setRfc(dto.getRfc());
        posInfo.setRazonSocial(dto.getRazonSocial());
        posInfo.setRegimenFiscal(dto.getRegimenFiscal());
        posInfo.setCodigoPostal(dto.getCodigoPostal());
        posInfo.setDireccionFiscal(dto.getDireccionFiscal());
        posInfo.setUsoCfdi(dto.getUsoCfdi());
        posInfo.setEmailFacturacion(dto.getEmailFacturacion());
        posInfo.setNotas(dto.getNotas());
        posInfo.setVendedorAsignado(dto.getVendedorAsignado());

        if (dto.getEsFrecuente() != null) posInfo.setEsFrecuente(dto.getEsFrecuente());
        if (dto.getDescuentoPreferencial() != null) {
            posInfo.setDescuentoPreferencial(BigDecimal.valueOf(dto.getDescuentoPreferencial()));
        }

        if (dto.getCategoriaId() != null) {
            CategoriaCliente nuevaCat = categoriaRepository.findById(dto.getCategoriaId()).orElse(null);
            posInfo.setCategoria(nuevaCat);
        }

        posInfoRepository.save(posInfo);
        cliente.setPosInfo(posInfo);
        Cliente clienteGuardado = clienteRepository.save(cliente);

        return mapToDto(clienteGuardado);
    }

    // ====================================================================
    // 5. OPERACIONES MASIVAS
    // ====================================================================
    @Override
    @Transactional
    public void assignCategoryToClients(List<Integer> clienteIds, Integer categoriaId) {
        if (clienteIds == null || clienteIds.isEmpty() || categoriaId == null) return;

        CategoriaCliente categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría", "id", categoriaId));

        List<Cliente> clientes = clienteRepository.findAllById(clienteIds);

        for (Cliente cliente : clientes) {
            if (cliente.getRegistrationChannel() == OrderChannel.POS && cliente.getPosInfo() != null) {
                cliente.getPosInfo().setCategoria(categoria);
            }
        }

        // Batch save para mejor rendimiento
        clienteRepository.saveAll(clientes);
    }

    @Override
    @Transactional
    public void bulkToggleClientes(List<Integer> clienteIds, Boolean activo) {
        if (clienteIds == null || clienteIds.isEmpty() || activo == null) return;

        List<Cliente> clientes = clienteRepository.findAllById(clienteIds);

        clientes.stream()
                .filter(c -> c.getRegistrationChannel() == OrderChannel.POS)
                .forEach(c -> c.setActivo(activo));

        clienteRepository.saveAll(clientes);
    }

    // ====================================================================
    // 6. OPERACIONES INDIVIDUALES
    // ====================================================================
    @Override
    @Transactional
    public ClientePosDto toggleClienteActivo(Integer id, boolean activo) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));
        cliente.setActivo(activo);
        Cliente saved = clienteRepository.save(cliente);
        return mapToDto(saved);
    }

    @Override
    @Transactional
    public ClientePosDto toggleClienteFrecuente(Integer id, boolean esFrecuente) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));
        ClientePosInfo posInfo = cliente.getPosInfo();
        if (posInfo == null) {
            posInfo = ClientePosInfo.builder().cliente(cliente).build();
            posInfo = posInfoRepository.save(posInfo);
            cliente.setPosInfo(posInfo);
        }
        posInfo.setEsFrecuente(esFrecuente);
        posInfoRepository.save(posInfo);
        return mapToDto(cliente);
    }

    @Override
    @Transactional
    public void deletePosClient(Integer id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", id));
        if (pedidoRepository.existsByClienteId(id)) {
            throw new ResourceConflictException("El cliente tiene ventas. Desactívelo en su lugar.");
        }
        clienteRepository.delete(cliente);
    }

    // ====================================================================
    // 7. CATÁLOGO Y ESTADÍSTICAS
    // ====================================================================
    @Override
    @Transactional(readOnly = true)
    public List<CategoriaClienteDto> getAllCategorias() {
        return categoriaRepository.findAll().stream()
                .map(this::mapCategoriaToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ClientePosStatsSummaryDto getPosStatsSummary() {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        ZoneId zoneId = ZoneId.systemDefault();
        Date todayStart = Date.from(now.atStartOfDay(zoneId).toInstant());
        Date todayEnd = Date.from(now.atTime(LocalTime.MAX).atZone(zoneId).toInstant());
        Date weekStart = Date.from(now.minusDays(7).atStartOfDay(zoneId).toInstant());
        Date monthStart = Date.from(now.minusMonths(1).atStartOfDay(zoneId).toInstant());

        long totalPOS = clienteRepository.countByRegistrationChannel(OrderChannel.POS);
        long totalOnline = clienteRepository.countByRegistrationChannel(OrderChannel.ONLINE);
        long posHoy = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(OrderChannel.POS, todayStart, todayEnd);
        long posSemana = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(OrderChannel.POS, weekStart, todayEnd);
        long posMes = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(OrderChannel.POS, monthStart, todayEnd);
        long onlineHoy = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(OrderChannel.ONLINE, todayStart, todayEnd);
        long onlineSemana = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(OrderChannel.ONLINE, weekStart, todayEnd);
        long onlineMes = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(OrderChannel.ONLINE, monthStart, todayEnd);
        long frecuentes = posInfoRepository.countFrecuentes();
        double porcentajeFrecuentes = totalPOS > 0 ? (frecuentes * 100.0) / totalPOS : 0.0;

        Double ventasPOS = pedidoRepository.sumTotalByChannel(OrderChannel.POS);
        Double ventasOnline = pedidoRepository.sumTotalByChannel(OrderChannel.ONLINE);
        Long pedidosPOS = pedidoRepository.countByChannel(OrderChannel.POS);
        Long pedidosOnline = pedidoRepository.countByChannel(OrderChannel.ONLINE);
        Double ticketPOS = pedidosPOS > 0 ? ventasPOS / pedidosPOS : 0.0;
        Double ticketOnline = pedidosOnline > 0 ? ventasOnline / pedidosOnline : 0.0;

        return ClientePosStatsSummaryDto.builder()
                .totalClientesPOS(totalPOS).totalClientesOnline(totalOnline)
                .clientesPosHoy(posHoy).clientesPosSemana(posSemana).clientesPosMes(posMes)
                .clientesOnlineHoy(onlineHoy).clientesOnlineSemana(onlineSemana).clientesOnlineMes(onlineMes)
                .clientesFrecuentes(frecuentes).porcentajeFrecuentes(porcentajeFrecuentes)
                .ventasTotalesPOS(ventasPOS).ventasTotalesOnline(ventasOnline)
                .ticketPromedioPOS(ticketPOS).ticketPromedioOnline(ticketOnline)
                .build();
    }

    @Override
    public boolean existsById(Integer id) {
        return clienteRepository.existsById(id);
    }

    // ====================================================================
    // MAPPERS
    // ====================================================================

    private ClientePosDto mapToDto(Cliente cliente) {
        return mapToDto(cliente, null);
    }

    private ClientePosDto mapToDto(Cliente cliente, ClienteRepository.ClienteStatsProjection stats) {
        ClientePosInfo posInfo = cliente.getPosInfo();

        CategoriaClienteDto catDto = null;
        if (posInfo != null && posInfo.getCategoria() != null) {
            catDto = mapCategoriaToDto(posInfo.getCategoria());
        }

        Long totalCompras = stats != null ? Optional.ofNullable(stats.getTotalCompras()).orElse(0L) : 0L;
        Double montoTotal = stats != null ? Optional.ofNullable(stats.getMontoTotal()).orElse(0.0) : 0.0;
        Date ultimaCompra = stats != null ? stats.getUltimaCompra() : null;
        String estadoUltimoPedido = stats != null ? stats.getEstadoUltimoPedido() : "N/A";

        boolean tieneDatos = posInfo != null && posInfo.getRfc() != null &&
                !posInfo.getRfc().isBlank() && !posInfo.getRfc().equals("XAXX010101000");

        return ClientePosDto.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .telefono(cliente.getTelefono())
                .fechaRegistro(cliente.getFechaRegistro())
                .activo(cliente.getActivo())
                .emailFacturacion(posInfo != null ? posInfo.getEmailFacturacion() : null)
                .rfc(posInfo != null ? posInfo.getRfc() : null)
                .razonSocial(posInfo != null ? posInfo.getRazonSocial() : null)
                .tieneDatosFiscales(tieneDatos)
                .notas(posInfo != null ? posInfo.getNotas() : null)
                .vendedorAsignado(posInfo != null ? posInfo.getVendedorAsignado() : null)
                .esFrecuente(posInfo != null ? posInfo.getEsFrecuente() : false)
                .descuentoPreferencial(posInfo != null && posInfo.getDescuentoPreferencial() != null
                        ? posInfo.getDescuentoPreferencial().doubleValue() : 0.0)
                .categoria(catDto)
                .totalCompras(totalCompras)
                .montoTotalGastado(montoTotal)
                .ultimaCompra(ultimaCompra)
                .estadoUltimoPedido(estadoUltimoPedido)
                .build();
    }

    private CategoriaClienteDto mapCategoriaToDto(CategoriaCliente entity) {
        return CategoriaClienteDto.builder()
                .id(entity.getId())
                .nombre(entity.getNombre())
                .clave(entity.getClave())
                .color(entity.getColor())
                .descripcion(entity.getDescripcion())
                .build();
    }
}