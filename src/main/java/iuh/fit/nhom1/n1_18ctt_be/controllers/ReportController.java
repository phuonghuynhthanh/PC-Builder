package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final OrderRepository orderRepository;
    private final ImportSlipRepository importSlipRepository;

    /**
     * Helper method to calculate start and end dates from globalPeriod (number of days)
     */
    private LocalDate[] calculateDateRangeFromGlobalPeriod(Integer globalPeriod) {
        if (globalPeriod == null || globalPeriod <= 0) {
            return null;
        }
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(globalPeriod - 1); // -1 to include today
        return new LocalDate[]{startDate, endDate};
    }

    @GetMapping("/revenue")
    public String revenueReport(
            @RequestParam(value = "globalPeriod", required = false) Integer globalPeriod,
            @RequestParam(value = "period", defaultValue = "month") String period,
            @RequestParam(value = "revenueByTimePeriod", required = false) String revenueByTimePeriod,
            @RequestParam(value = "revenueByTimeStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByTimeStartDate,
            @RequestParam(value = "revenueByTimeEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByTimeEndDate,
            @RequestParam(value = "revenueByStatusStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByStatusStartDate,
            @RequestParam(value = "revenueByStatusEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByStatusEndDate,
            @RequestParam(value = "revenueByPaymentStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByPaymentStartDate,
            @RequestParam(value = "revenueByPaymentEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByPaymentEndDate,
            @RequestParam(value = "revenueByCategoryLimit", required = false) Integer revenueByCategoryLimit,
            @RequestParam(value = "revenueByCategoryStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByCategoryStartDate,
            @RequestParam(value = "revenueByCategoryEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByCategoryEndDate,
            @RequestParam(value = "revenueByProductLimit", required = false) Integer revenueByProductLimit,
            @RequestParam(value = "revenueByProductStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByProductStartDate,
            @RequestParam(value = "revenueByProductEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revenueByProductEndDate,
            @RequestParam(value = "profitAnalysisPeriod", required = false) String profitAnalysisPeriod,
            @RequestParam(value = "profitAnalysisStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate profitAnalysisStartDate,
            @RequestParam(value = "profitAnalysisEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate profitAnalysisEndDate,
            Model model) {
        model.addAttribute("pageTitle", "Báo cáo Doanh thu");
        model.addAttribute("period", period);
        model.addAttribute("globalPeriod", globalPeriod);
        
        // Calculate date range from globalPeriod if provided
        LocalDate[] globalDateRange = calculateDateRangeFromGlobalPeriod(globalPeriod);
        LocalDate globalStartDate = globalDateRange != null ? globalDateRange[0] : null;
        LocalDate globalEndDate = globalDateRange != null ? globalDateRange[1] : null;
        
        // Revenue by Time - Use globalPeriod dates if available
        String shortRange = globalPeriod != null && globalPeriod <= 90 ? "day" : period;
        String timePeriod = revenueByTimePeriod != null ? revenueByTimePeriod : shortRange;
        LocalDate timeStartDate = revenueByTimeStartDate != null ? revenueByTimeStartDate : globalStartDate;
        LocalDate timeEndDate = revenueByTimeEndDate != null ? revenueByTimeEndDate : globalEndDate;
        model.addAttribute("revenueByTimePeriod", timePeriod);
        model.addAttribute("revenueByTimeStartDate", timeStartDate);
        model.addAttribute("revenueByTimeEndDate", timeEndDate);
        // Note: getRevenueByTimePeriod only accepts period, not dates. Service may need update.
        model.addAttribute("revenueByTime", reportService.getRevenueByTimePeriod(timePeriod));
        
        // Revenue by Status - Use globalPeriod dates if available
        LocalDate statusStartDate = revenueByStatusStartDate != null ? revenueByStatusStartDate : globalStartDate;
        LocalDate statusEndDate = revenueByStatusEndDate != null ? revenueByStatusEndDate : globalEndDate;
        model.addAttribute("revenueByStatusStartDate", statusStartDate);
        model.addAttribute("revenueByStatusEndDate", statusEndDate);
        // Note: getRevenueByOrderStatus doesn't accept dates. Service may need update.
        model.addAttribute("revenueByStatus", reportService.getRevenueByOrderStatus());
        
        // Revenue by Payment - Use globalPeriod dates if available
        LocalDate paymentStartDate = revenueByPaymentStartDate != null ? revenueByPaymentStartDate : globalStartDate;
        LocalDate paymentEndDate = revenueByPaymentEndDate != null ? revenueByPaymentEndDate : globalEndDate;
        model.addAttribute("revenueByPaymentStartDate", paymentStartDate);
        model.addAttribute("revenueByPaymentEndDate", paymentEndDate);
        // Note: getRevenueByPaymentMethod doesn't accept dates. Service may need update.
        model.addAttribute("revenueByPayment", reportService.getRevenueByPaymentMethod());
        
        // Revenue by Category
        int categoryLimit = revenueByCategoryLimit != null ? revenueByCategoryLimit : 5;
        model.addAttribute("revenueByCategoryLimit", categoryLimit);
        LocalDate categoryStartDate = revenueByCategoryStartDate != null ? revenueByCategoryStartDate : globalStartDate;
        LocalDate categoryEndDate = revenueByCategoryEndDate != null ? revenueByCategoryEndDate : globalEndDate;
        model.addAttribute("revenueByCategoryStartDate", categoryStartDate);
        model.addAttribute("revenueByCategoryEndDate", categoryEndDate);
        // Note: getRevenueByCategory doesn't accept dates. Service may need update.
        model.addAttribute("revenueByCategory", reportService.getRevenueByCategory(categoryLimit));
        
        // Revenue by Product
        int productLimit = revenueByProductLimit != null ? revenueByProductLimit : 5;
        model.addAttribute("revenueByProductLimit", productLimit);
        LocalDate productStartDate = revenueByProductStartDate != null ? revenueByProductStartDate : globalStartDate;
        LocalDate productEndDate = revenueByProductEndDate != null ? revenueByProductEndDate : globalEndDate;
        model.addAttribute("revenueByProductStartDate", productStartDate);
        model.addAttribute("revenueByProductEndDate", productEndDate);
        // Note: getRevenueByProduct doesn't accept dates. Service may need update.
        model.addAttribute("revenueByProduct", reportService.getRevenueByProduct(productLimit));
        
        // Profit Analysis - Use globalPeriod dates if available
        String profitPeriod = profitAnalysisPeriod != null ? profitAnalysisPeriod : period;
        LocalDate profitStartDate = profitAnalysisStartDate != null ? profitAnalysisStartDate : globalStartDate;
        LocalDate profitEndDate = profitAnalysisEndDate != null ? profitAnalysisEndDate : globalEndDate;
        model.addAttribute("profitAnalysisPeriod", profitPeriod);
        model.addAttribute("profitAnalysisStartDate", profitStartDate);
        model.addAttribute("profitAnalysisEndDate", profitEndDate);
        // Note: getProfitAnalysis only accepts period, not dates. Service may need update.
        model.addAttribute("profitAnalysis", reportService.getProfitAnalysis(profitPeriod));
        
        return "admin/reports/revenue";
    }

    @GetMapping("/orders")
    public String ordersReport(
            @RequestParam(value = "globalPeriod", required = false) Integer globalPeriod,
            @RequestParam(value = "period", defaultValue = "month") String period,
            @RequestParam(value = "ordersByTimeStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByTimeStartDate,
            @RequestParam(value = "ordersByTimeEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByTimeEndDate,
            @RequestParam(value = "ordersByTimeStatus", required = false) OrderStatus ordersByTimeStatus,
            @RequestParam(value = "ordersByStatusStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByStatusStartDate,
            @RequestParam(value = "ordersByStatusEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByStatusEndDate,
            @RequestParam(value = "ordersByPaymentStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByPaymentStartDate,
            @RequestParam(value = "ordersByPaymentEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByPaymentEndDate,
            @RequestParam(value = "ordersByPaymentStatus", required = false) OrderStatus ordersByPaymentStatus,
            @RequestParam(value = "averageOrderValueStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate averageOrderValueStartDate,
            @RequestParam(value = "averageOrderValueEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate averageOrderValueEndDate,
            @RequestParam(value = "averageOrderValueStatus", required = false) OrderStatus averageOrderValueStatus,
            @RequestParam(value = "ordersByHourStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByHourStartDate,
            @RequestParam(value = "ordersByHourEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ordersByHourEndDate,
            @RequestParam(value = "ordersByHourStatus", required = false) OrderStatus ordersByHourStatus,
            Model model) {
        model.addAttribute("pageTitle", "Báo cáo Đơn hàng");
        model.addAttribute("period", period);
        model.addAttribute("globalPeriod", globalPeriod);
        model.addAttribute("orderStatuses", OrderStatus.values());
        
        // Calculate date range from globalPeriod if provided
        LocalDate[] globalDateRange = calculateDateRangeFromGlobalPeriod(globalPeriod);
        LocalDate globalStartDate = globalDateRange != null ? globalDateRange[0] : null;
        LocalDate globalEndDate = globalDateRange != null ? globalDateRange[1] : null;
        
        // Orders by Time - Use globalPeriod dates if available
        LocalDate timeStartDate = ordersByTimeStartDate != null ? ordersByTimeStartDate : globalStartDate;
        LocalDate timeEndDate = ordersByTimeEndDate != null ? ordersByTimeEndDate : globalEndDate;
        model.addAttribute("ordersByTimeStartDate", timeStartDate);
        model.addAttribute("ordersByTimeEndDate", timeEndDate);
        model.addAttribute("ordersByTimeStatus", ordersByTimeStatus);
        if (timeStartDate != null || timeEndDate != null || ordersByTimeStatus != null) {
            model.addAttribute("ordersByTime", reportService.getOrdersByTimePeriod(period, timeStartDate, timeEndDate, ordersByTimeStatus));
        } else {
            model.addAttribute("ordersByTime", reportService.getOrdersByTimePeriod(period));
        }
        
        // Orders by Status - Use globalPeriod dates if available
        LocalDate statusStartDate = ordersByStatusStartDate != null ? ordersByStatusStartDate : globalStartDate;
        LocalDate statusEndDate = ordersByStatusEndDate != null ? ordersByStatusEndDate : globalEndDate;
        model.addAttribute("ordersByStatusStartDate", statusStartDate);
        model.addAttribute("ordersByStatusEndDate", statusEndDate);
        if (statusStartDate != null || statusEndDate != null) {
            model.addAttribute("ordersByStatus", reportService.getOrdersByStatus(statusStartDate, statusEndDate));
        } else {
            model.addAttribute("ordersByStatus", reportService.getOrdersByStatus());
        }
        
        // Orders by Payment - Use globalPeriod dates if available
        LocalDate paymentStartDate = ordersByPaymentStartDate != null ? ordersByPaymentStartDate : globalStartDate;
        LocalDate paymentEndDate = ordersByPaymentEndDate != null ? ordersByPaymentEndDate : globalEndDate;
        model.addAttribute("ordersByPaymentStartDate", paymentStartDate);
        model.addAttribute("ordersByPaymentEndDate", paymentEndDate);
        model.addAttribute("ordersByPaymentStatus", ordersByPaymentStatus);
        if (paymentStartDate != null || paymentEndDate != null || ordersByPaymentStatus != null) {
            model.addAttribute("ordersByPayment", reportService.getOrdersByPaymentMethod(paymentStartDate, paymentEndDate, ordersByPaymentStatus));
        } else {
            model.addAttribute("ordersByPayment", reportService.getOrdersByPaymentMethod());
        }
        
        // Average Order Value - Use globalPeriod dates if available
        LocalDate aovStartDate = averageOrderValueStartDate != null ? averageOrderValueStartDate : globalStartDate;
        LocalDate aovEndDate = averageOrderValueEndDate != null ? averageOrderValueEndDate : globalEndDate;
        model.addAttribute("averageOrderValueStartDate", aovStartDate);
        model.addAttribute("averageOrderValueEndDate", aovEndDate);
        model.addAttribute("averageOrderValueStatus", averageOrderValueStatus);
        if (aovStartDate != null || aovEndDate != null || averageOrderValueStatus != null) {
            model.addAttribute("averageOrderValue", reportService.getAverageOrderValue(period, aovStartDate, aovEndDate, averageOrderValueStatus));
        } else {
            model.addAttribute("averageOrderValue", reportService.getAverageOrderValue(period));
        }
        
        // Orders by Hour - Use globalPeriod dates if available
        LocalDate hourStartDate = ordersByHourStartDate != null ? ordersByHourStartDate : globalStartDate;
        LocalDate hourEndDate = ordersByHourEndDate != null ? ordersByHourEndDate : globalEndDate;
        model.addAttribute("ordersByHourStartDate", hourStartDate);
        model.addAttribute("ordersByHourEndDate", hourEndDate);
        model.addAttribute("ordersByHourStatus", ordersByHourStatus);
        if (hourStartDate != null || hourEndDate != null || ordersByHourStatus != null) {
            model.addAttribute("ordersByHour", reportService.getOrdersByHour(hourStartDate, hourEndDate, ordersByHourStatus));
        } else {
            model.addAttribute("ordersByHour", reportService.getOrdersByHour());
        }
        
        return "admin/reports/orders";
    }

    @GetMapping("/products")
    public String productsReport(
            @RequestParam(value = "globalPeriod", required = false) Integer globalPeriod,
            @RequestParam(value = "topSellingProductsLimit", required = false) Integer topSellingProductsLimit,
            @RequestParam(value = "topSellingProductsStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topSellingProductsStartDate,
            @RequestParam(value = "topSellingProductsEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topSellingProductsEndDate,
            @RequestParam(value = "productsByCategoryStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate productsByCategoryStartDate,
            @RequestParam(value = "productsByCategoryEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate productsByCategoryEndDate,
            @RequestParam(value = "productsByStatusStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate productsByStatusStartDate,
            @RequestParam(value = "productsByStatusEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate productsByStatusEndDate,
            @RequestParam(value = "lowStockThreshold", required = false) Integer lowStockThreshold,
            @RequestParam(value = "lowStockLimit", required = false) Integer lowStockLimit,
            @RequestParam(value = "productsByPriceRangeType", required = false) String productsByPriceRangeType,
            Model model) {
        model.addAttribute("pageTitle", "Báo cáo Sản phẩm");
        model.addAttribute("globalPeriod", globalPeriod);
        
        // Calculate date range from globalPeriod if provided
        LocalDate[] globalDateRange = calculateDateRangeFromGlobalPeriod(globalPeriod);
        LocalDate globalStartDate = globalDateRange != null ? globalDateRange[0] : null;
        LocalDate globalEndDate = globalDateRange != null ? globalDateRange[1] : null;
        
        // Top Selling Products - Use globalPeriod dates if available
        int sellingLimit = topSellingProductsLimit != null ? topSellingProductsLimit : 5;
        LocalDate sellingStartDate = topSellingProductsStartDate != null ? topSellingProductsStartDate : globalStartDate;
        LocalDate sellingEndDate = topSellingProductsEndDate != null ? topSellingProductsEndDate : globalEndDate;
        model.addAttribute("topSellingProductsLimit", sellingLimit);
        model.addAttribute("topSellingProductsStartDate", sellingStartDate);
        model.addAttribute("topSellingProductsEndDate", sellingEndDate);
        if (sellingStartDate != null && sellingEndDate != null) {
            model.addAttribute("topSellingProducts", reportService.getTopSellingProductsByQuantity(sellingLimit, sellingStartDate, sellingEndDate));
        } else {
            model.addAttribute("topSellingProducts", reportService.getTopSellingProductsByQuantity(sellingLimit));
        }
        
        // Products by Category - Use globalPeriod dates if available
        LocalDate categoryStartDate = productsByCategoryStartDate != null ? productsByCategoryStartDate : globalStartDate;
        LocalDate categoryEndDate = productsByCategoryEndDate != null ? productsByCategoryEndDate : globalEndDate;
        model.addAttribute("productsByCategoryStartDate", categoryStartDate);
        model.addAttribute("productsByCategoryEndDate", categoryEndDate);
        if (categoryStartDate != null && categoryEndDate != null) {
            model.addAttribute("productsByCategory", reportService.getProductsByCategory(categoryStartDate, categoryEndDate));
        } else {
            model.addAttribute("productsByCategory", reportService.getProductsByCategory());
        }
        
        // Products by Status - Use globalPeriod dates if available
        LocalDate statusStartDate = productsByStatusStartDate != null ? productsByStatusStartDate : globalStartDate;
        LocalDate statusEndDate = productsByStatusEndDate != null ? productsByStatusEndDate : globalEndDate;
        model.addAttribute("productsByStatusStartDate", statusStartDate);
        model.addAttribute("productsByStatusEndDate", statusEndDate);
        if (statusStartDate != null && statusEndDate != null) {
            model.addAttribute("productsByStatus", reportService.getProductsByStatus(statusStartDate, statusEndDate));
        } else {
            model.addAttribute("productsByStatus", reportService.getProductsByStatus());
        }
        
        // Low Stock Products
        int threshold = lowStockThreshold != null ? lowStockThreshold : 50;
        int lowLimit = lowStockLimit != null ? lowStockLimit : 20;
        model.addAttribute("lowStockThreshold", threshold);
        model.addAttribute("lowStockLimit", lowLimit);
        model.addAttribute("lowStockProducts", reportService.getLowStockProducts(threshold, lowLimit));
        
        // Products by Price Range
        String priceRangeType = productsByPriceRangeType != null ? productsByPriceRangeType : "all";
        model.addAttribute("productsByPriceRangeType", priceRangeType);
        model.addAttribute("productsByPriceRange", reportService.getProductsByPriceRange(priceRangeType));
        
        return "admin/reports/products";
    }

    @GetMapping("/users")
    public String usersReport(
            @RequestParam(value = "globalPeriod", required = false) Integer globalPeriod,
            @RequestParam(value = "period", defaultValue = "month") String period,
            @RequestParam(value = "newUsersByTimePeriod", required = false) String newUsersByTimePeriod,
            @RequestParam(value = "newUsersByTimeStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newUsersByTimeStartDate,
            @RequestParam(value = "newUsersByTimeEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newUsersByTimeEndDate,
            @RequestParam(value = "usersByStatusStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate usersByStatusStartDate,
            @RequestParam(value = "usersByStatusEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate usersByStatusEndDate,
            @RequestParam(value = "usersByRoleStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate usersByRoleStartDate,
            @RequestParam(value = "usersByRoleEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate usersByRoleEndDate,
            @RequestParam(value = "topCustomersByOrdersLimit", required = false) Integer topCustomersByOrdersLimit,
            @RequestParam(value = "topCustomersByOrdersStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topCustomersByOrdersStartDate,
            @RequestParam(value = "topCustomersByOrdersEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topCustomersByOrdersEndDate,
            @RequestParam(value = "topCustomersByRevenueLimit", required = false) Integer topCustomersByRevenueLimit,
            @RequestParam(value = "topCustomersByRevenueStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topCustomersByRevenueStartDate,
            @RequestParam(value = "topCustomersByRevenueEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topCustomersByRevenueEndDate,
            Model model) {
        model.addAttribute("pageTitle", "Báo cáo Người dùng");
        model.addAttribute("period", period);
        model.addAttribute("globalPeriod", globalPeriod);
        
        // Calculate date range from globalPeriod if provided
        LocalDate[] globalDateRange = calculateDateRangeFromGlobalPeriod(globalPeriod);
        LocalDate globalStartDate = globalDateRange != null ? globalDateRange[0] : null;
        LocalDate globalEndDate = globalDateRange != null ? globalDateRange[1] : null;
        
        // New Users by Time - Use globalPeriod dates if available
        String usersPeriod = newUsersByTimePeriod != null ? newUsersByTimePeriod : period;
        LocalDate usersStartDate = newUsersByTimeStartDate != null ? newUsersByTimeStartDate : globalStartDate;
        LocalDate usersEndDate = newUsersByTimeEndDate != null ? newUsersByTimeEndDate : globalEndDate;
        model.addAttribute("newUsersByTimePeriod", usersPeriod);
        model.addAttribute("newUsersByTimeStartDate", usersStartDate);
        model.addAttribute("newUsersByTimeEndDate", usersEndDate);
        // Note: getNewUsersByTimePeriod only accepts period, not dates. Service may need update.
        model.addAttribute("newUsersByTime", reportService.getNewUsersByTimePeriod(usersPeriod));
        
        // Users by Status - Use globalPeriod dates if available
        LocalDate statusStartDate = usersByStatusStartDate != null ? usersByStatusStartDate : globalStartDate;
        LocalDate statusEndDate = usersByStatusEndDate != null ? usersByStatusEndDate : globalEndDate;
        model.addAttribute("usersByStatusStartDate", statusStartDate);
        model.addAttribute("usersByStatusEndDate", statusEndDate);
        // Note: getUsersByStatus doesn't accept dates. Service may need update.
        model.addAttribute("usersByStatus", reportService.getUsersByStatus());
        
        // Users by Role - Use globalPeriod dates if available
        LocalDate roleStartDate = usersByRoleStartDate != null ? usersByRoleStartDate : globalStartDate;
        LocalDate roleEndDate = usersByRoleEndDate != null ? usersByRoleEndDate : globalEndDate;
        model.addAttribute("usersByRoleStartDate", roleStartDate);
        model.addAttribute("usersByRoleEndDate", roleEndDate);
        // Note: getUsersByRole doesn't accept dates. Service may need update.
        model.addAttribute("usersByRole", reportService.getUsersByRole());
        
        // Top Customers by Orders
        int ordersLimit = topCustomersByOrdersLimit != null ? topCustomersByOrdersLimit : 5;
        LocalDate ordersStartDate = topCustomersByOrdersStartDate != null ? topCustomersByOrdersStartDate : globalStartDate;
        LocalDate ordersEndDate = topCustomersByOrdersEndDate != null ? topCustomersByOrdersEndDate : globalEndDate;
        model.addAttribute("topCustomersByOrdersLimit", ordersLimit);
        model.addAttribute("topCustomersByOrdersStartDate", ordersStartDate);
        model.addAttribute("topCustomersByOrdersEndDate", ordersEndDate);
        // Note: getTopCustomersByOrderCount doesn't accept dates. Service may need update.
        model.addAttribute("topCustomersByOrders", reportService.getTopCustomersByOrderCount(ordersLimit));
        
        // Top Customers by Revenue
        int revenueLimit = topCustomersByRevenueLimit != null ? topCustomersByRevenueLimit : 5;
        LocalDate revenueStartDate = topCustomersByRevenueStartDate != null ? topCustomersByRevenueStartDate : globalStartDate;
        LocalDate revenueEndDate = topCustomersByRevenueEndDate != null ? topCustomersByRevenueEndDate : globalEndDate;
        model.addAttribute("topCustomersByRevenueLimit", revenueLimit);
        model.addAttribute("topCustomersByRevenueStartDate", revenueStartDate);
        model.addAttribute("topCustomersByRevenueEndDate", revenueEndDate);
        // Note: getTopCustomersByRevenue doesn't accept dates. Service may need update.
        model.addAttribute("topCustomersByRevenue", reportService.getTopCustomersByRevenue(revenueLimit));
        
        return "admin/reports/users";
    }

    @GetMapping("/imports")
    public String importsReport(
            @RequestParam(value = "globalPeriod", required = false) Integer globalPeriod,
            @RequestParam(value = "period", defaultValue = "month") String period,
            @RequestParam(value = "importCostsByTimePeriod", required = false) String importCostsByTimePeriod,
            @RequestParam(value = "importCostsByTimeStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate importCostsByTimeStartDate,
            @RequestParam(value = "importCostsByTimeEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate importCostsByTimeEndDate,
            @RequestParam(value = "importCostsBySupplierLimit", required = false) Integer importCostsBySupplierLimit,
            @RequestParam(value = "importCostsBySupplierStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate importCostsBySupplierStartDate,
            @RequestParam(value = "importCostsBySupplierEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate importCostsBySupplierEndDate,
            @RequestParam(value = "topImportedProductsLimit", required = false) Integer topImportedProductsLimit,
            @RequestParam(value = "topImportedProductsStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topImportedProductsStartDate,
            @RequestParam(value = "topImportedProductsEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate topImportedProductsEndDate,
            @RequestParam(value = "importSlipsByStatusStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate importSlipsByStatusStartDate,
            @RequestParam(value = "importSlipsByStatusEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate importSlipsByStatusEndDate,
            Model model) {
        model.addAttribute("pageTitle", "Báo cáo Nhập kho");
        model.addAttribute("period", period);
        model.addAttribute("globalPeriod", globalPeriod);
        
        // Calculate date range from globalPeriod if provided
        LocalDate[] globalDateRange = calculateDateRangeFromGlobalPeriod(globalPeriod);
        LocalDate globalStartDate = globalDateRange != null ? globalDateRange[0] : null;
        LocalDate globalEndDate = globalDateRange != null ? globalDateRange[1] : null;
        
        // Import Costs by Time - Use globalPeriod dates if available
        String costsPeriod = importCostsByTimePeriod != null ? importCostsByTimePeriod : period;
        LocalDate costsStartDate = importCostsByTimeStartDate != null ? importCostsByTimeStartDate : globalStartDate;
        LocalDate costsEndDate = importCostsByTimeEndDate != null ? importCostsByTimeEndDate : globalEndDate;
        model.addAttribute("importCostsByTimePeriod", costsPeriod);
        model.addAttribute("importCostsByTimeStartDate", costsStartDate);
        model.addAttribute("importCostsByTimeEndDate", costsEndDate);
        if (costsStartDate != null && costsEndDate != null) {
            model.addAttribute("importCostsByTime", reportService.getImportCostsByTimePeriod(costsPeriod, costsStartDate, costsEndDate));
        } else {
            model.addAttribute("importCostsByTime", reportService.getImportCostsByTimePeriod(costsPeriod));
        }
        
        // Import Costs by Supplier - Use globalPeriod dates if available
        int supplierLimit = importCostsBySupplierLimit != null ? importCostsBySupplierLimit : 5;
        LocalDate supplierStartDate = importCostsBySupplierStartDate != null ? importCostsBySupplierStartDate : globalStartDate;
        LocalDate supplierEndDate = importCostsBySupplierEndDate != null ? importCostsBySupplierEndDate : globalEndDate;
        model.addAttribute("importCostsBySupplierLimit", supplierLimit);
        model.addAttribute("importCostsBySupplierStartDate", supplierStartDate);
        model.addAttribute("importCostsBySupplierEndDate", supplierEndDate);
        if (supplierStartDate != null && supplierEndDate != null) {
            model.addAttribute("importCostsBySupplier", reportService.getImportCostsBySupplier(supplierLimit, supplierStartDate, supplierEndDate));
        } else {
            model.addAttribute("importCostsBySupplier", reportService.getImportCostsBySupplier());
        }
        
        // Top Imported Products - Use globalPeriod dates if available
        int productsLimit = topImportedProductsLimit != null ? topImportedProductsLimit : 5;
        LocalDate productsStartDate = topImportedProductsStartDate != null ? topImportedProductsStartDate : globalStartDate;
        LocalDate productsEndDate = topImportedProductsEndDate != null ? topImportedProductsEndDate : globalEndDate;
        model.addAttribute("topImportedProductsLimit", productsLimit);
        model.addAttribute("topImportedProductsStartDate", productsStartDate);
        model.addAttribute("topImportedProductsEndDate", productsEndDate);
        if (productsStartDate != null && productsEndDate != null) {
            model.addAttribute("topImportedProducts", reportService.getTopImportedProducts(productsLimit, productsStartDate, productsEndDate));
        } else {
            model.addAttribute("topImportedProducts", reportService.getTopImportedProducts(productsLimit));
        }
        
        // Import Slips by Status - Use globalPeriod dates if available
        LocalDate slipsStartDate = importSlipsByStatusStartDate != null ? importSlipsByStatusStartDate : globalStartDate;
        LocalDate slipsEndDate = importSlipsByStatusEndDate != null ? importSlipsByStatusEndDate : globalEndDate;
        model.addAttribute("importSlipsByStatusStartDate", slipsStartDate);
        model.addAttribute("importSlipsByStatusEndDate", slipsEndDate);
        if (slipsStartDate != null && slipsEndDate != null) {
            model.addAttribute("importSlipsByStatus", reportService.getImportSlipsByStatus(slipsStartDate, slipsEndDate));
        } else {
            model.addAttribute("importSlipsByStatus", reportService.getImportSlipsByStatus());
        }
        
        return "admin/reports/imports";
    }

    @GetMapping("/dashboard")
    public String reportsDashboard(
            @RequestParam(value = "globalPeriod", required = false) Integer globalPeriod,
            @RequestParam(value = "period", defaultValue = "month") String period,
            @RequestParam(value = "trendingMetricsPeriod", required = false) String trendingMetricsPeriod,
            @RequestParam(value = "trendingMetricsStartDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate trendingMetricsStartDate,
            @RequestParam(value = "trendingMetricsEndDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate trendingMetricsEndDate,
            Model model) {
        model.addAttribute("pageTitle", "Tổng quan");
        model.addAttribute("period", period);
        model.addAttribute("globalPeriod", globalPeriod);
        
        // Calculate date range from globalPeriod if provided
        LocalDate[] globalDateRange = calculateDateRangeFromGlobalPeriod(globalPeriod);
        LocalDate globalStartDate = globalDateRange != null ? globalDateRange[0] : null;
        LocalDate globalEndDate = globalDateRange != null ? globalDateRange[1] : null;
        
        String metricsPeriod = trendingMetricsPeriod != null ? trendingMetricsPeriod : period;
        LocalDate metricsStartDate = trendingMetricsStartDate != null ? trendingMetricsStartDate : globalStartDate;
        LocalDate metricsEndDate = trendingMetricsEndDate != null ? trendingMetricsEndDate : globalEndDate;
        model.addAttribute("trendingMetricsPeriod", metricsPeriod);
        model.addAttribute("trendingMetricsStartDate", metricsStartDate);
        model.addAttribute("trendingMetricsEndDate", metricsEndDate);
        model.addAttribute("kpis", reportService.getDashboardKPIs());
        if (metricsStartDate != null && metricsEndDate != null) {
            model.addAttribute("trendingMetrics", reportService.getTrendingMetrics(metricsPeriod, metricsStartDate, metricsEndDate));
        } else {
            model.addAttribute("trendingMetrics", reportService.getTrendingMetrics(metricsPeriod));
        }
        
        // Count pending orders (not COMPLETED and not CANCELLED)
        List<OrderStatus> pendingOrderStatuses = Arrays.asList(
            OrderStatus.PENDING,
            OrderStatus.PAYMENT_IN_PROGRESS,
            OrderStatus.CONFIRMED,
            OrderStatus.PACKING_READY,
            OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.PAID,
            OrderStatus.CONFIRMED_COMPLETION,
            OrderStatus.FAILED,
            OrderStatus.EXPIRED
        );
        long pendingOrdersCount = orderRepository.countPendingOrders(pendingOrderStatuses);
        model.addAttribute("pendingOrdersCount", pendingOrdersCount);
        
        // Count pending import slips (not COMPLETED and not CANCELLED)
        List<SlipStatus> finalSlipStatuses = Arrays.asList(SlipStatus.COMPLETED, SlipStatus.CANCELLED);
        long pendingImportSlipsCount = importSlipRepository.countPendingImportSlips(finalSlipStatuses);
        model.addAttribute("pendingImportSlipsCount", pendingImportSlipsCount);
        
        return "admin/reports/dashboard";
    }
}

