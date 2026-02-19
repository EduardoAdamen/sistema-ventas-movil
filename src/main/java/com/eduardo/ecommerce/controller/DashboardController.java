package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.*;
import com.eduardo.ecommerce.service.IDashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
// El dashboard es visible para todos los roles de administración
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER', 'PRODUCT_MANAGER')")
public class DashboardController {

    private final IDashboardService dashboardService;

    public DashboardController(IDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 📊 1. Resumen general (KPIs para tarjetas)
     * Devuelve totales de ingresos, pedidos, clientes y productos con bajo stock.
     */
    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryDto> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    /**
     * 📈 2. Ventas por mes (para gráfico de líneas o barras)
     * Devuelve los ingresos agrupados por mes de los últimos 12 meses.
     */
    @GetMapping("/sales-over-time")
    public ResponseEntity<List<SalesOverTimeDto>> getSalesOverTime() {
        return ResponseEntity.ok(dashboardService.getMonthlySales());
    }

    /**
     * 🛒 3. Productos más vendidos (para tabla de top productos)
     * Devuelve el top 5 de productos por unidades vendidas.
     */
    @GetMapping("/top-products")
    public ResponseEntity<List<TopProductDto>> getTopProducts() {
        return ResponseEntity.ok(dashboardService.getTopSellingProducts());
    }

    @GetMapping("/low-stock-products")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')") // Solo roles de gestión de producto
    public ResponseEntity<List<LowStockProductDto>> getLowStockProducts() {
        return ResponseEntity.ok(dashboardService.getLowStockProducts());
    }

    /**
     * 👥 4. Nuevos clientes recientes (para lista de actividad)
     * Devuelve los últimos 5 clientes que se han registrado.
     */
    @GetMapping("/recent-customers")
    public ResponseEntity<List<RecentCustomerDto>> getRecentCustomers() {
        return ResponseEntity.ok(dashboardService.getRecentCustomers());
    }
}