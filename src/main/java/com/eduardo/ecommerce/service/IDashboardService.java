package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.*;
import java.util.List;

public interface IDashboardService {
    DashboardSummaryDto getSummary();
    List<SalesOverTimeDto> getMonthlySales();
    List<TopProductDto> getTopSellingProducts();
    List<RecentCustomerDto> getRecentCustomers();

    // --- MÉTODO QUE FALTABA ---
    List<LowStockProductDto> getLowStockProducts();
}