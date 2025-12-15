package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ReportService {
    // Revenue Reports
    BigDecimal getRevenueByDateRange(LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getRevenueByTimePeriod(String period); // day, week, month, year
    List<Map<String, Object>> getRevenueByOrderStatus();
    List<Map<String, Object>> getRevenueByPaymentMethod();
    List<Map<String, Object>> getRevenueByCategory(int limit);
    List<Map<String, Object>> getRevenueByProduct(int limit);
    List<Map<String, Object>> getProfitAnalysis(String period);
    
    // Order Reports
    List<Map<String, Object>> getOrdersByTimePeriod(String period);
    List<Map<String, Object>> getOrdersByTimePeriod(String period, LocalDate startDate, LocalDate endDate, OrderStatus status);
    List<Map<String, Object>> getOrdersByStatus();
    List<Map<String, Object>> getOrdersByStatus(LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getOrdersByPaymentMethod();
    List<Map<String, Object>> getOrdersByPaymentMethod(LocalDate startDate, LocalDate endDate, OrderStatus status);
    List<Map<String, Object>> getAverageOrderValue(String period);
    List<Map<String, Object>> getAverageOrderValue(String period, LocalDate startDate, LocalDate endDate, OrderStatus status);
    List<Map<String, Object>> getOrdersByHour();
    List<Map<String, Object>> getOrdersByHour(LocalDate startDate, LocalDate endDate, OrderStatus status);
    
    // Product Reports
    List<Map<String, Object>> getTopSellingProductsByQuantity(int limit);
    List<Map<String, Object>> getTopSellingProductsByQuantity(int limit, LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getProductsByCategory();
    List<Map<String, Object>> getProductsByCategory(LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getLowStockProducts(int threshold);
    List<Map<String, Object>> getLowStockProducts(int threshold, int limit);
    List<Map<String, Object>> getProductsByStatus();
    List<Map<String, Object>> getProductsByStatus(LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getProductsByPriceRange();
    List<Map<String, Object>> getProductsByPriceRange(String type); // all, active, inactive
    
    // User Reports
    List<Map<String, Object>> getNewUsersByTimePeriod(String period);
    List<Map<String, Object>> getUsersByStatus();
    List<Map<String, Object>> getUsersByRole();
    List<Map<String, Object>> getTopCustomersByOrderCount(int limit);
    List<Map<String, Object>> getTopCustomersByRevenue(int limit);
    
    // Import/Inventory Reports
    List<Map<String, Object>> getImportCostsByTimePeriod(String period);
    List<Map<String, Object>> getImportCostsByTimePeriod(String period, LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getImportCostsBySupplier();
    List<Map<String, Object>> getImportCostsBySupplier(int limit, LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getTopImportedProducts(int limit);
    List<Map<String, Object>> getTopImportedProducts(int limit, LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getImportSlipsByStatus();
    List<Map<String, Object>> getImportSlipsByStatus(LocalDate startDate, LocalDate endDate);
    
    // Voucher Reports
    List<Map<String, Object>> getVoucherUsageByTimePeriod(String period);
    List<Map<String, Object>> getVoucherDiscountValue();
    List<Map<String, Object>> getVoucherEffectiveness();
    
    // Dashboard Overview
    Map<String, Object> getDashboardKPIs();
    List<Map<String, Object>> getTrendingMetrics(String period);
    List<Map<String, Object>> getTrendingMetrics(String period, LocalDate startDate, LocalDate endDate);
    Map<String, Object> getPeriodComparison(String period);
}