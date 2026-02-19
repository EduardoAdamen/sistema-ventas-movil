package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.BusinessLimitsConfig;
import com.eduardo.ecommerce.model.dto.*;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.DetallePedidoRepository;
import com.eduardo.ecommerce.repository.PedidoRepository;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.service.IDashboardService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ✅ MEDIO-014 FIX: DashboardServiceImpl con Cache implementado
 *
 * Implementa cache para evitar queries pesadas repetidas:
 * - getSummary: cache 5 minutos
 * - getMonthlySales: cache 15 minutos
 * - getTopSellingProducts: cache 10 minutos
 * - getRecentCustomers: cache 2 minutos
 * - getLowStockProducts: cache 5 minutos
 *
 * @author Sistema de Performance
 * @since MEDIO-014 fix
 */
@Slf4j
@Service
public class DashboardServiceImpl implements IDashboardService {

    private final BusinessLimitsConfig businessLimits;
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final DetallePedidoRepository detallePedidoRepository;

    public DashboardServiceImpl(BusinessLimitsConfig businessLimits,
                                PedidoRepository pedidoRepository,
                                ClienteRepository clienteRepository,
                                ProductoRepository productoRepository,
                                DetallePedidoRepository detallePedidoRepository) {
        this.businessLimits = businessLimits;
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
    }

    /**
     * ✅ MEDIO-014 FIX: Cache de resumen del dashboard - 5 minutos
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "dashboardSummary", key = "'summary'")
    public DashboardSummaryDto getSummary() {
        log.debug("📊 Calculando resumen del dashboard (NO CACHEADO)");
        return DashboardSummaryDto.builder()
                .totalRevenue(pedidoRepository.findTotalRevenue())
                .totalOrders(pedidoRepository.count())
                .totalCustomers(clienteRepository.count())
                .lowStockProducts(productoRepository.countByStockLessThanEqual(businessLimits.getProductoStockMinimoThreshold()))
                .build();
    }

    /**
     * ✅ MEDIO-014 FIX: Cache de ventas mensuales - 15 minutos
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "monthlySales", key = "'last12months'")
    public List<SalesOverTimeDto> getMonthlySales() {
        log.debug("📈 Calculando ventas mensuales (NO CACHEADO)");
        Date twelveMonthsAgo = Date.from(LocalDate.now().minusMonths(12).atStartOfDay(ZoneId.systemDefault()).toInstant());

        List<Object[]> rawData = pedidoRepository.findMonthlySalesDataSince(twelveMonthsAgo);

        return rawData.stream()
                .map(row -> {
                    Integer year = (Integer) row[0];
                    Integer month = (Integer) row[1];
                    BigDecimal revenue = (BigDecimal) row[2];

                    String monthString = (month < 10 ? "0" : "") + month;
                    String formattedMonth = year + "-" + monthString;

                    return new SalesOverTimeDto(formattedMonth, revenue);
                })
                .collect(Collectors.toList());
    }

    /**
     * ✅ MEDIO-014 FIX: Cache de productos más vendidos - 10 minutos
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "topProducts", key = "'top5'")
    public List<TopProductDto> getTopSellingProducts() {
        log.debug("🏆 Calculando top productos (NO CACHEADO)");
        return detallePedidoRepository.findTopSellingProducts(PageRequest.of(0, 5));
    }

    /**
     * ✅ MEDIO-014 FIX: Cache de clientes recientes - 2 minutos
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "recentCustomers", key = "'recent5'")
    public List<RecentCustomerDto> getRecentCustomers() {
        log.debug("👥 Obteniendo clientes recientes (NO CACHEADO)");
        return clienteRepository.findTop5ByOrderByIdDesc().stream()
                .map(cliente -> new RecentCustomerDto(
                        cliente.getId(),
                        cliente.getNombre() + " " + cliente.getApellido(),
                        cliente.getUsuario().getEmail(),
                        cliente.getFechaRegistro()))
                .collect(Collectors.toList());
    }

    /**
     * ✅ MEDIO-014 FIX: Cache de productos con bajo stock - 5 minutos
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lowStockProducts", key = "'lowstock'")
    public List<LowStockProductDto> getLowStockProducts() {
        log.debug("⚠️ Calculando productos con bajo stock (NO CACHEADO)");
        return productoRepository.findTop5ByStockLessThanEqualOrderByStockAsc(businessLimits.getProductoStockMinimoThreshold()).stream()
                .map(producto -> LowStockProductDto.builder()
                        .id(producto.getId())
                        .nombre(producto.getNombre())
                        .stock(producto.getStock())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * ✅ MEDIO-014 FIX: Método para invalidar todos los caches del dashboard
     * Llamar cuando se crea un pedido o se actualiza un producto
     */
    @CacheEvict(value = {"dashboardSummary", "topProducts", "monthlySales", "lowStockProducts"}, allEntries = true)
    public void evictDashboardCaches() {
        log.info("🗑️ Caches del dashboard invalidados");
    }

    /**
     * ✅ MEDIO-014 FIX: Método para invalidar cache de clientes
     * Llamar cuando se registra un nuevo cliente
     */
    @CacheEvict(value = "recentCustomers", allEntries = true)
    public void evictCustomerCache() {
        log.info("🗑️ Cache de clientes recientes invalidado");
    }
}