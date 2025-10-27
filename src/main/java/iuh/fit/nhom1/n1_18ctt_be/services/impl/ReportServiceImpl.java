package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.*;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.*;
import iuh.fit.nhom1.n1_18ctt_be.services.ReportService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ImportSlipRepository importSlipRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final VoucherRepository voucherRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ImportSlipDetailRepository importSlipDetailRepository;
    private final RoleRepository roleRepository;
    private final HotPCConfigRepository hotPCConfigRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // Revenue Reports
    @Override
    public BigDecimal getRevenueByDateRange(LocalDate startDate, LocalDate endDate) {
        String jpql = "SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o " +
                      "WHERE DATE(o.orderDate) BETWEEN :startDate AND :endDate " +
                      "AND o.status IN :statuses";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("startDate", startDate);
        query.setParameter("endDate", endDate);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        return (BigDecimal) query.getSingleResult();
    }

    @Override
    public List<Map<String, Object>> getRevenueByTimePeriod(String period) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(o.orderDate) as date, COALESCE(SUM(o.totalPrice), 0) as revenue " +
                       "FROM Order o WHERE o.status IN :statuses " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY DATE(o.orderDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(o.orderDate) as year, WEEK(o.orderDate) as week, " +
                       "COALESCE(SUM(o.totalPrice), 0) as revenue " +
                       "FROM Order o WHERE o.status IN :statuses " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), WEEK(o.orderDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(o.orderDate) as year, MONTH(o.orderDate) as month, " +
                       "COALESCE(SUM(o.totalPrice), 0) as revenue " +
                       "FROM Order o WHERE o.status IN :statuses " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY year, month";
                break;
            default: // year
                jpql = "SELECT YEAR(o.orderDate) as year, COALESCE(SUM(o.totalPrice), 0) as revenue " +
                       "FROM Order o WHERE o.status IN :statuses " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((BigDecimal) row[1]).doubleValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((BigDecimal) row[2]).doubleValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((BigDecimal) row[2]).doubleValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((BigDecimal) row[1]).doubleValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getRevenueByOrderStatus() {
        String jpql = "SELECT o.status, COALESCE(SUM(o.totalPrice), 0) as revenue " +
                      "FROM Order o GROUP BY o.status ORDER BY revenue DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            OrderStatus status = (OrderStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getRevenueByPaymentMethod() {
        String jpql = "SELECT o.orderType, COALESCE(SUM(o.totalPrice), 0) as revenue " +
                      "FROM Order o WHERE o.status IN :statuses " +
                      "GROUP BY o.orderType ORDER BY revenue DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            OrderType orderType = (OrderType) row[0];
            map.put("label", orderType.getDisplayName());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getRevenueByCategory(int limit) {
        String jpql = "SELECT c.categoryName, COALESCE(SUM(od.quantity * od.unitPrice), 0) as revenue " +
                      "FROM OrderDetail od " +
                      "JOIN od.product p " +
                      "JOIN p.category c " +
                      "JOIN od.order o " +
                      "WHERE o.status IN :statuses " +
                      "GROUP BY c.categoryId, c.categoryName " +
                      "ORDER BY revenue DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getRevenueByProduct(int limit) {
        String jpql = "SELECT p.productName, COALESCE(SUM(od.quantity * od.unitPrice), 0) as revenue " +
                      "FROM OrderDetail od " +
                      "JOIN od.product p " +
                      "JOIN od.order o " +
                      "WHERE o.status IN :statuses " +
                      "GROUP BY p.productId, p.productName " +
                      "ORDER BY revenue DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProfitAnalysis(String period) {
        String jpqlOrders = "SELECT DATE(o.orderDate) as date, COALESCE(SUM(o.totalPrice), 0) as revenue " +
                           "FROM Order o WHERE o.status IN :statuses " +
                           "AND o.orderDate >= :startDate " +
                           "GROUP BY DATE(o.orderDate) ORDER BY date";
        String jpqlImports = "SELECT DATE(is.importDate) as date, COALESCE(SUM(is.totalPrice), 0) as cost " +
                            "FROM ImportSlip is WHERE is.status IN :statuses " +
                            "AND is.importDate >= :startDate " +
                            "GROUP BY DATE(is.importDate) ORDER BY date";
        
        Query queryOrders = entityManager.createQuery(jpqlOrders);
        queryOrders.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        queryOrders.setParameter("startDate", LocalDateTime.now().minusMonths(6));
        
        Query queryImports = entityManager.createQuery(jpqlImports);
        queryImports.setParameter("statuses", Arrays.asList(SlipStatus.CONFIRMED_FULL, SlipStatus.CONFIRMED_PARTIAL));
        queryImports.setParameter("startDate", LocalDateTime.now().minusMonths(6));
        
        Map<String, BigDecimal> revenueMap = new HashMap<>();
        Map<String, BigDecimal> costMap = new HashMap<>();
        
        queryOrders.getResultList().forEach(row -> {
            Object[] arr = (Object[]) row;
            revenueMap.put(arr[0].toString(), (BigDecimal) arr[1]);
        });
        
        queryImports.getResultList().forEach(row -> {
            Object[] arr = (Object[]) row;
            costMap.put(arr[0].toString(), (BigDecimal) arr[1]);
        });
        
        Set<String> allDates = new HashSet<>(revenueMap.keySet());
        allDates.addAll(costMap.keySet());
        
        return allDates.stream().sorted().map(date -> {
            Map<String, Object> map = new HashMap<>();
            map.put("date", date);
            map.put("revenue", revenueMap.getOrDefault(date, BigDecimal.ZERO).doubleValue());
            map.put("cost", costMap.getOrDefault(date, BigDecimal.ZERO).doubleValue());
            map.put("profit", revenueMap.getOrDefault(date, BigDecimal.ZERO)
                    .subtract(costMap.getOrDefault(date, BigDecimal.ZERO)).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    // Order Reports
    @Override
    public List<Map<String, Object>> getOrdersByTimePeriod(String period) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(o.orderDate) as date, COUNT(o) as count " +
                       "FROM Order o WHERE o.orderDate >= :startDate " +
                       "GROUP BY DATE(o.orderDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(o.orderDate) as year, WEEK(o.orderDate) as week, COUNT(o) as count " +
                       "FROM Order o WHERE o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), WEEK(o.orderDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(o.orderDate) as year, MONTH(o.orderDate) as month, COUNT(o) as count " +
                       "FROM Order o WHERE o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(o.orderDate) as year, COUNT(o) as count " +
                       "FROM Order o WHERE o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((Long) row[2]).intValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((Long) row[2]).intValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getOrdersByStatus() {
        String jpql = "SELECT o.status, COUNT(o) as count FROM Order o GROUP BY o.status ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            OrderStatus status = (OrderStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getOrdersByPaymentMethod() {
        String jpql = "SELECT o.orderType, COUNT(o) as count " +
                      "FROM Order o GROUP BY o.orderType ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            OrderType orderType = (OrderType) row[0];
            map.put("label", orderType.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getAverageOrderValue(String period) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(o.orderDate) as date, AVG(o.totalPrice) as avg " +
                       "FROM Order o WHERE o.status IN :statuses AND o.orderDate >= :startDate " +
                       "GROUP BY DATE(o.orderDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(o.orderDate) as year, WEEK(o.orderDate) as week, AVG(o.totalPrice) as avg " +
                       "FROM Order o WHERE o.status IN :statuses AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), WEEK(o.orderDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(o.orderDate) as year, MONTH(o.orderDate) as month, AVG(o.totalPrice) as avg " +
                       "FROM Order o WHERE o.status IN :statuses AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(o.orderDate) as year, AVG(o.totalPrice) as avg " +
                       "FROM Order o WHERE o.status IN :statuses AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((Double) row[1]).doubleValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((Double) row[2]).doubleValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((Double) row[2]).doubleValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((Double) row[1]).doubleValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getOrdersByHour() {
        String jpql = "SELECT HOUR(o.orderDate) as hour, COUNT(o) as count " +
                      "FROM Order o WHERE o.orderDate >= :startDate " +
                      "GROUP BY HOUR(o.orderDate) ORDER BY hour";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("startDate", LocalDateTime.now().minusMonths(3));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0] + ":00");
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    // Overloaded methods with filters
    @Override
    public List<Map<String, Object>> getOrdersByTimePeriod(String period, LocalDate startDate, LocalDate endDate, OrderStatus status) {
        String jpql;
        StringBuilder whereClause = new StringBuilder();
        if (startDate != null || endDate != null || status != null) {
            whereClause.append(" WHERE ");
            List<String> conditions = new ArrayList<>();
            if (startDate != null) {
                conditions.add("DATE(o.orderDate) >= :startDate");
            }
            if (endDate != null) {
                conditions.add("DATE(o.orderDate) <= :endDate");
            }
            if (status != null) {
                conditions.add("o.status = :status");
            }
            whereClause.append(String.join(" AND ", conditions));
        } else {
            whereClause.append(" WHERE o.orderDate >= :defaultStartDate");
        }

        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(o.orderDate) as date, COUNT(o) as count " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY DATE(o.orderDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(o.orderDate) as year, WEEK(o.orderDate) as week, COUNT(o) as count " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY YEAR(o.orderDate), WEEK(o.orderDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(o.orderDate) as year, MONTH(o.orderDate) as month, COUNT(o) as count " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(o.orderDate) as year, COUNT(o) as count " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY YEAR(o.orderDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        if (startDate != null) query.setParameter("startDate", startDate);
        if (endDate != null) query.setParameter("endDate", endDate);
        if (status != null) query.setParameter("status", status);
        if (startDate == null && endDate == null && status == null) {
            query.setParameter("defaultStartDate", LocalDateTime.now().minusMonths(12));
        }
        
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((Long) row[2]).intValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((Long) row[2]).intValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getOrdersByStatus(LocalDate startDate, LocalDate endDate) {
        StringBuilder jpql = new StringBuilder("SELECT o.status, COUNT(o) as count FROM Order o");
        List<String> conditions = new ArrayList<>();
        if (startDate != null) {
            conditions.add("DATE(o.orderDate) >= :startDate");
        }
        if (endDate != null) {
            conditions.add("DATE(o.orderDate) <= :endDate");
        }
        if (!conditions.isEmpty()) {
            jpql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        jpql.append(" GROUP BY o.status ORDER BY count DESC");
        
        Query query = entityManager.createQuery(jpql.toString());
        if (startDate != null) query.setParameter("startDate", startDate);
        if (endDate != null) query.setParameter("endDate", endDate);
        
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            OrderStatus orderStatus = (OrderStatus) row[0];
            map.put("label", orderStatus.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getOrdersByPaymentMethod(LocalDate startDate, LocalDate endDate, OrderStatus status) {
        StringBuilder jpql = new StringBuilder("SELECT o.orderType, COUNT(o) as count FROM Order o");
        List<String> conditions = new ArrayList<>();
        if (startDate != null) {
            conditions.add("DATE(o.orderDate) >= :startDate");
        }
        if (endDate != null) {
            conditions.add("DATE(o.orderDate) <= :endDate");
        }
        if (status != null) {
            conditions.add("o.status = :status");
        }
        if (!conditions.isEmpty()) {
            jpql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        jpql.append(" GROUP BY o.orderType ORDER BY count DESC");
        
        Query query = entityManager.createQuery(jpql.toString());
        if (startDate != null) query.setParameter("startDate", startDate);
        if (endDate != null) query.setParameter("endDate", endDate);
        if (status != null) query.setParameter("status", status);
        
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            OrderType orderType = (OrderType) row[0];
            map.put("label", orderType.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getAverageOrderValue(String period, LocalDate startDate, LocalDate endDate, OrderStatus status) {
        String jpql;
        StringBuilder whereClause = new StringBuilder();
        List<String> conditions = new ArrayList<>();
        
        if (status != null) {
            conditions.add("o.status = :status");
        } else {
            conditions.add("o.status IN :statuses");
        }
        if (startDate != null) {
            conditions.add("DATE(o.orderDate) >= :startDate");
        }
        if (endDate != null) {
            conditions.add("DATE(o.orderDate) <= :endDate");
        }
        
        if (!conditions.isEmpty()) {
            whereClause.append(" WHERE ").append(String.join(" AND ", conditions));
        } else {
            whereClause.append(" WHERE o.status IN :statuses AND o.orderDate >= :defaultStartDate");
        }

        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(o.orderDate) as date, AVG(o.totalPrice) as avg " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY DATE(o.orderDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(o.orderDate) as year, WEEK(o.orderDate) as week, AVG(o.totalPrice) as avg " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY YEAR(o.orderDate), WEEK(o.orderDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(o.orderDate) as year, MONTH(o.orderDate) as month, AVG(o.totalPrice) as avg " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(o.orderDate) as year, AVG(o.totalPrice) as avg " +
                       "FROM Order o" + whereClause + " " +
                       "GROUP BY YEAR(o.orderDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        if (status != null) {
            query.setParameter("status", status);
        } else {
            query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        }
        if (startDate != null) query.setParameter("startDate", startDate);
        if (endDate != null) query.setParameter("endDate", endDate);
        if (startDate == null && endDate == null && status == null) {
            query.setParameter("defaultStartDate", LocalDateTime.now().minusMonths(12));
        }
        
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((Double) row[1]).doubleValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((Double) row[2]).doubleValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((Double) row[2]).doubleValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((Double) row[1]).doubleValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getOrdersByHour(LocalDate startDate, LocalDate endDate, OrderStatus status) {
        StringBuilder jpql = new StringBuilder("SELECT HOUR(o.orderDate) as hour, COUNT(o) as count FROM Order o");
        List<String> conditions = new ArrayList<>();
        if (startDate != null) {
            conditions.add("DATE(o.orderDate) >= :startDate");
        }
        if (endDate != null) {
            conditions.add("DATE(o.orderDate) <= :endDate");
        }
        if (status != null) {
            conditions.add("o.status = :status");
        }
        if (!conditions.isEmpty()) {
            jpql.append(" WHERE ").append(String.join(" AND ", conditions));
        } else {
            jpql.append(" WHERE o.orderDate >= :defaultStartDate");
        }
        jpql.append(" GROUP BY HOUR(o.orderDate) ORDER BY hour");
        
        Query query = entityManager.createQuery(jpql.toString());
        if (startDate != null) query.setParameter("startDate", startDate);
        if (endDate != null) query.setParameter("endDate", endDate);
        if (status != null) query.setParameter("status", status);
        if (startDate == null && endDate == null && status == null) {
            query.setParameter("defaultStartDate", LocalDateTime.now().minusMonths(3));
        }
        
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0] + ":00");
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    // Product Reports
    @Override
    public List<Map<String, Object>> getTopSellingProductsByQuantity(int limit) {
        String jpql = "SELECT p.productName, SUM(od.quantity) as totalQuantity " +
                      "FROM OrderDetail od " +
                      "JOIN od.product p " +
                      "JOIN od.order o " +
                      "WHERE o.status IN :statuses " +
                      "GROUP BY p.productId, p.productName " +
                      "ORDER BY totalQuantity DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProductsByCategory() {
        String jpql = "SELECT c.categoryName, COUNT(p) as count " +
                      "FROM Product p JOIN p.category c " +
                      "GROUP BY c.categoryId, c.categoryName ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getLowStockProducts(int threshold) {
        String jpql = "SELECT p.productName, p.stockQuantity " +
                      "FROM Product p " +
                      "WHERE p.stockQuantity <= :threshold " +
                      "ORDER BY p.stockQuantity ASC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("threshold", threshold);
        query.setMaxResults(20);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Integer) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProductsByStatus() {
        String jpql = "SELECT p.status, COUNT(p) as count " +
                      "FROM Product p GROUP BY p.status ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            ProductStatus status = (ProductStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProductsByPriceRange() {
        String jpql = "SELECT pp.price FROM ProductPrice pp " +
                      "WHERE pp.endDate IS NULL OR pp.endDate > CURRENT_TIMESTAMP " +
                      "ORDER BY pp.price";
        Query query = entityManager.createQuery(jpql);
        List<BigDecimal> prices = query.getResultList();
        
        Map<String, Integer> ranges = new LinkedHashMap<>();
        ranges.put("0-1M", 0);
        ranges.put("1M-5M", 0);
        ranges.put("5M-10M", 0);
        ranges.put("10M-20M", 0);
        ranges.put("20M+", 0);
        
        for (BigDecimal price : prices) {
            double value = price.doubleValue();
            if (value < 1000000) ranges.put("0-1M", ranges.get("0-1M") + 1);
            else if (value < 5000000) ranges.put("1M-5M", ranges.get("1M-5M") + 1);
            else if (value < 10000000) ranges.put("5M-10M", ranges.get("5M-10M") + 1);
            else if (value < 20000000) ranges.put("10M-20M", ranges.get("10M-20M") + 1);
            else ranges.put("20M+", ranges.get("20M+") + 1);
        }
        
        return ranges.entrySet().stream().map(entry -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", entry.getKey());
            map.put("value", entry.getValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getTopSellingProductsByQuantity(int limit, LocalDate startDate, LocalDate endDate) {
        String jpql = "SELECT p.productName, SUM(od.quantity) as totalQuantity " +
                      "FROM OrderDetail od " +
                      "JOIN od.product p " +
                      "JOIN od.order o " +
                      "WHERE o.status IN :statuses ";
        if (startDate != null && endDate != null) {
            jpql += "AND DATE(o.orderDate) BETWEEN :startDate AND :endDate ";
        }
        jpql += "GROUP BY p.productId, p.productName " +
                "ORDER BY totalQuantity DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        }
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProductsByCategory(LocalDate startDate, LocalDate endDate) {
        // Products by category doesn't typically need date filter as it's current state
        // But if needed, we can filter by products created in date range
        String jpql = "SELECT c.categoryName, COUNT(p) as count " +
                      "FROM Product p JOIN p.category c ";
        if (startDate != null && endDate != null) {
            jpql += "WHERE DATE(p.createdAt) BETWEEN :startDate AND :endDate ";
        }
        jpql += "GROUP BY c.categoryId, c.categoryName ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        }
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getLowStockProducts(int threshold, int limit) {
        String jpql = "SELECT p.productName, p.stockQuantity " +
                      "FROM Product p " +
                      "WHERE p.stockQuantity <= :threshold " +
                      "ORDER BY p.stockQuantity ASC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("threshold", threshold);
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Integer) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProductsByStatus(LocalDate startDate, LocalDate endDate) {
        // Products by status doesn't typically need date filter as it's current state
        // But if needed, we can filter by products created in date range
        String jpql = "SELECT p.status, COUNT(p) as count " +
                      "FROM Product p ";
        if (startDate != null && endDate != null) {
            jpql += "WHERE DATE(p.createdAt) BETWEEN :startDate AND :endDate ";
        }
        jpql += "GROUP BY p.status ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        }
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            ProductStatus status = (ProductStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getProductsByPriceRange(String type) {
        String jpql = "SELECT pp.price FROM ProductPrice pp " +
                      "JOIN pp.product p " +
                      "WHERE pp.endDate IS NULL OR pp.endDate > CURRENT_TIMESTAMP ";
        if ("active".equals(type)) {
            jpql += "AND p.status = :activeStatus ";
        } else if ("inactive".equals(type)) {
            jpql += "AND p.status != :activeStatus ";
        }
        jpql += "ORDER BY pp.price";
        Query query = entityManager.createQuery(jpql);
        if ("active".equals(type) || "inactive".equals(type)) {
            query.setParameter("activeStatus", ProductStatus.ACTIVE);
        }
        List<BigDecimal> prices = query.getResultList();
        
        Map<String, Integer> ranges = new LinkedHashMap<>();
        ranges.put("0-1M", 0);
        ranges.put("1M-5M", 0);
        ranges.put("5M-10M", 0);
        ranges.put("10M-20M", 0);
        ranges.put("20M+", 0);
        
        for (BigDecimal price : prices) {
            double value = price.doubleValue();
            if (value < 1000000) ranges.put("0-1M", ranges.get("0-1M") + 1);
            else if (value < 5000000) ranges.put("1M-5M", ranges.get("1M-5M") + 1);
            else if (value < 10000000) ranges.put("5M-10M", ranges.get("5M-10M") + 1);
            else if (value < 20000000) ranges.put("10M-20M", ranges.get("10M-20M") + 1);
            else ranges.put("20M+", ranges.get("20M+") + 1);
        }
        
        return ranges.entrySet().stream().map(entry -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", entry.getKey());
            map.put("value", entry.getValue());
            return map;
        }).collect(Collectors.toList());
    }

    // User Reports
    @Override
    public List<Map<String, Object>> getNewUsersByTimePeriod(String period) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(u.createdAt) as date, COUNT(u) as count " +
                       "FROM User u WHERE u.createdAt >= :startDate " +
                       "GROUP BY DATE(u.createdAt) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(u.createdAt) as year, WEEK(u.createdAt) as week, COUNT(u) as count " +
                       "FROM User u WHERE u.createdAt >= :startDate " +
                       "GROUP BY YEAR(u.createdAt), WEEK(u.createdAt) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(u.createdAt) as year, MONTH(u.createdAt) as month, COUNT(u) as count " +
                       "FROM User u WHERE u.createdAt >= :startDate " +
                       "GROUP BY YEAR(u.createdAt), MONTH(u.createdAt) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(u.createdAt) as year, COUNT(u) as count " +
                       "FROM User u WHERE u.createdAt >= :startDate " +
                       "GROUP BY YEAR(u.createdAt) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((Long) row[2]).intValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((Long) row[2]).intValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getUsersByStatus() {
        String jpql = "SELECT u.status, COUNT(u) as count " +
                      "FROM User u GROUP BY u.status ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            UserStatus status = (UserStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getUsersByRole() {
        String jpql = "SELECT r.roleName, COUNT(u) as count " +
                      "FROM User u JOIN u.role r " +
                      "GROUP BY r.roleId, r.roleName ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            RoleType roleType = (RoleType) row[0];
            map.put("label", roleType.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getTopCustomersByOrderCount(int limit) {
        String jpql = "SELECT u.fullName, COUNT(o) as orderCount " +
                      "FROM Order o JOIN o.user u " +
                      "GROUP BY u.userId, u.fullName " +
                      "ORDER BY orderCount DESC";
        Query query = entityManager.createQuery(jpql);
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0] != null ? row[0].toString() : "Unknown");
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getTopCustomersByRevenue(int limit) {
        String jpql = "SELECT u.fullName, COALESCE(SUM(o.totalPrice), 0) as revenue " +
                      "FROM Order o JOIN o.user u " +
                      "WHERE o.status IN :statuses " +
                      "GROUP BY u.userId, u.fullName " +
                      "ORDER BY revenue DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0] != null ? row[0].toString() : "Unknown");
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    // Import/Inventory Reports
    @Override
    public List<Map<String, Object>> getImportCostsByTimePeriod(String period) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(is.importDate) as date, COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses " +
                       "AND is.importDate >= :startDate " +
                       "GROUP BY DATE(is.importDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(is.importDate) as year, WEEK(is.importDate) as week, " +
                       "COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses " +
                       "AND is.importDate >= :startDate " +
                       "GROUP BY YEAR(is.importDate), WEEK(is.importDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(is.importDate) as year, MONTH(is.importDate) as month, " +
                       "COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses " +
                       "AND is.importDate >= :startDate " +
                       "GROUP BY YEAR(is.importDate), MONTH(is.importDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(is.importDate) as year, COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses " +
                       "AND is.importDate >= :startDate " +
                       "GROUP BY YEAR(is.importDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(SlipStatus.CONFIRMED_FULL, SlipStatus.CONFIRMED_PARTIAL));
        query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((BigDecimal) row[1]).doubleValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((BigDecimal) row[2]).doubleValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((BigDecimal) row[2]).doubleValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((BigDecimal) row[1]).doubleValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getImportCostsBySupplier() {
        String jpql = "SELECT s.supplierName, COALESCE(SUM(is.totalPrice), 0) as cost " +
                      "FROM ImportSlip is JOIN is.supplier s " +
                      "WHERE is.status IN :statuses " +
                      "GROUP BY s.supplierId, s.supplierName " +
                      "ORDER BY cost DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(SlipStatus.CONFIRMED_FULL, SlipStatus.CONFIRMED_PARTIAL));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getTopImportedProducts(int limit) {
        String jpql = "SELECT p.productName, SUM(isd.quantity) as totalQuantity " +
                      "FROM ImportSlipDetail isd " +
                      "JOIN isd.product p " +
                      "JOIN isd.importSlip is " +
                      "WHERE is.status = :status " +
                      "GROUP BY p.productId, p.productName " +
                      "ORDER BY totalQuantity DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("status", SlipStatus.COMPLETED);
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getImportSlipsByStatus() {
        String jpql = "SELECT is.status, COUNT(is) as count " +
                      "FROM ImportSlip is GROUP BY is.status ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            SlipStatus status = (SlipStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getImportCostsByTimePeriod(String period, LocalDate startDate, LocalDate endDate) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(is.importDate) as date, COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses ";
                if (startDate != null && endDate != null) {
                    jpql += "AND DATE(is.importDate) BETWEEN :startDate AND :endDate ";
                }
                jpql += "GROUP BY DATE(is.importDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(is.importDate) as year, WEEK(is.importDate) as week, " +
                       "COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses ";
                if (startDate != null && endDate != null) {
                    jpql += "AND DATE(is.importDate) BETWEEN :startDate AND :endDate ";
                }
                jpql += "GROUP BY YEAR(is.importDate), WEEK(is.importDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(is.importDate) as year, MONTH(is.importDate) as month, " +
                       "COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses ";
                if (startDate != null && endDate != null) {
                    jpql += "AND DATE(is.importDate) BETWEEN :startDate AND :endDate ";
                }
                jpql += "GROUP BY YEAR(is.importDate), MONTH(is.importDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(is.importDate) as year, COALESCE(SUM(is.totalPrice), 0) as cost " +
                       "FROM ImportSlip is WHERE is.status IN :statuses ";
                if (startDate != null && endDate != null) {
                    jpql += "AND DATE(is.importDate) BETWEEN :startDate AND :endDate ";
                }
                jpql += "GROUP BY YEAR(is.importDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(SlipStatus.CONFIRMED_FULL, SlipStatus.CONFIRMED_PARTIAL));
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        } else {
            query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        }
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((BigDecimal) row[1]).doubleValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((BigDecimal) row[2]).doubleValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((BigDecimal) row[2]).doubleValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((BigDecimal) row[1]).doubleValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getImportCostsBySupplier(int limit, LocalDate startDate, LocalDate endDate) {
        String jpql = "SELECT s.supplierName, COALESCE(SUM(is.totalPrice), 0) as cost " +
                      "FROM ImportSlip is JOIN is.supplier s " +
                      "WHERE is.status IN :statuses ";
        if (startDate != null && endDate != null) {
            jpql += "AND DATE(is.importDate) BETWEEN :startDate AND :endDate ";
        }
        jpql += "GROUP BY s.supplierId, s.supplierName " +
                "ORDER BY cost DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(SlipStatus.CONFIRMED_FULL, SlipStatus.CONFIRMED_PARTIAL));
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        }
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getTopImportedProducts(int limit, LocalDate startDate, LocalDate endDate) {
        String jpql = "SELECT p.productName, SUM(isd.quantity) as totalQuantity " +
                      "FROM ImportSlipDetail isd " +
                      "JOIN isd.product p " +
                      "JOIN isd.importSlip is " +
                      "WHERE is.status = :status ";
        if (startDate != null && endDate != null) {
            jpql += "AND DATE(is.importDate) BETWEEN :startDate AND :endDate ";
        }
        jpql += "GROUP BY p.productId, p.productName " +
                "ORDER BY totalQuantity DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("status", SlipStatus.COMPLETED);
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        }
        if (limit > 0) query.setMaxResults(limit);
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getImportSlipsByStatus(LocalDate startDate, LocalDate endDate) {
        String jpql = "SELECT is.status, COUNT(is) as count " +
                      "FROM ImportSlip is ";
        if (startDate != null && endDate != null) {
            jpql += "WHERE DATE(is.importDate) BETWEEN :startDate AND :endDate ";
        }
        jpql += "GROUP BY is.status ORDER BY count DESC";
        Query query = entityManager.createQuery(jpql);
        if (startDate != null && endDate != null) {
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
        }
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            SlipStatus status = (SlipStatus) row[0];
            map.put("label", status.getDisplayName());
            map.put("value", ((Long) row[1]).intValue());
            return map;
        }).collect(Collectors.toList());
    }

    // Voucher Reports
    @Override
    public List<Map<String, Object>> getVoucherUsageByTimePeriod(String period) {
        String jpql;
        switch (period.toLowerCase()) {
            case "day":
                jpql = "SELECT DATE(o.orderDate) as date, COUNT(o) as count " +
                       "FROM Order o WHERE o.voucher IS NOT NULL " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY DATE(o.orderDate) ORDER BY date";
                break;
            case "week":
                jpql = "SELECT YEAR(o.orderDate) as year, WEEK(o.orderDate) as week, COUNT(o) as count " +
                       "FROM Order o WHERE o.voucher IS NOT NULL " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), WEEK(o.orderDate) ORDER BY year, week";
                break;
            case "month":
                jpql = "SELECT YEAR(o.orderDate) as year, MONTH(o.orderDate) as month, COUNT(o) as count " +
                       "FROM Order o WHERE o.voucher IS NOT NULL " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY year, month";
                break;
            default:
                jpql = "SELECT YEAR(o.orderDate) as year, COUNT(o) as count " +
                       "FROM Order o WHERE o.voucher IS NOT NULL " +
                       "AND o.orderDate >= :startDate " +
                       "GROUP BY YEAR(o.orderDate) ORDER BY year";
        }
        
        Query query = entityManager.createQuery(jpql);
        query.setParameter("startDate", LocalDateTime.now().minusMonths(12));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            if (period.equals("day")) {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            } else if (period.equals("week")) {
                map.put("label", row[0] + "-W" + row[1]);
                map.put("value", ((Long) row[2]).intValue());
            } else if (period.equals("month")) {
                map.put("label", row[0] + "-" + String.format("%02d", row[1]));
                map.put("value", ((Long) row[2]).intValue());
            } else {
                map.put("label", row[0].toString());
                map.put("value", ((Long) row[1]).intValue());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getVoucherDiscountValue() {
        String jpql = "SELECT v.code, COALESCE(SUM(o.totalPrice), 0) as totalDiscount " +
                      "FROM Order o JOIN o.voucher v " +
                      "WHERE o.status IN :statuses " +
                      "GROUP BY v.voucherId, v.code " +
                      "ORDER BY totalDiscount DESC";
        Query query = entityManager.createQuery(jpql);
        query.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        List<Object[]> results = query.getResultList();
        return results.stream().map(row -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", row[0].toString());
            map.put("value", ((BigDecimal) row[1]).doubleValue());
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> getVoucherEffectiveness() {
        List<Voucher> vouchers = voucherRepository.findAll();
        return vouchers.stream().map(v -> {
            Map<String, Object> map = new HashMap<>();
            map.put("label", v.getCode());
            double usageRate = v.getUsageLimit() > 0 
                ? (double) v.getUsageCount() / v.getUsageLimit() * 100 
                : 0;
            map.put("value", usageRate);
            map.put("usageCount", v.getUsageCount());
            map.put("usageLimit", v.getUsageLimit());
            return map;
        }).collect(Collectors.toList());
    }

    // Dashboard Overview
    @Override
    public Map<String, Object> getDashboardKPIs() {
        Map<String, Object> kpis = new HashMap<>();
        
        // Total Revenue
        String revenueJpql = "SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o " +
                            "WHERE o.status IN :statuses";
        Query revenueQuery = entityManager.createQuery(revenueJpql);
        revenueQuery.setParameter("statuses", Arrays.asList(OrderStatus.COMPLETED, OrderStatus.PAID));
        kpis.put("totalRevenue", ((BigDecimal) revenueQuery.getSingleResult()).doubleValue());
        
        // Total Orders
        kpis.put("totalOrders", orderRepository.count());
        
        // Total Users
        kpis.put("totalUsers", userRepository.count());
        
        // Total Products
        kpis.put("totalProducts", productRepository.count());
        
        // Total Cost (Import Costs)
        String costJpql = "SELECT COALESCE(SUM(is.totalPrice), 0) FROM ImportSlip is " +
                         "WHERE is.status IN :statuses";
        Query costQuery = entityManager.createQuery(costJpql);
        costQuery.setParameter("statuses", Arrays.asList(SlipStatus.CONFIRMED_FULL, SlipStatus.CONFIRMED_PARTIAL, SlipStatus.COMPLETED));
        BigDecimal totalCost = (BigDecimal) costQuery.getSingleResult();
        kpis.put("totalCost", totalCost.doubleValue());
        
        // Total Profit (Revenue - Import Costs)
        BigDecimal totalRevenue = (BigDecimal) revenueQuery.getSingleResult();
        kpis.put("totalProfit", totalRevenue.subtract(totalCost).doubleValue());
        
        // Total PC Configs
        kpis.put("totalPCConfigs", hotPCConfigRepository.count());
        
        return kpis;
    }

    @Override
    public List<Map<String, Object>> getTrendingMetrics(String period) {
        List<Map<String, Object>> revenue = getRevenueByTimePeriod(period);
        List<Map<String, Object>> orders = getOrdersByTimePeriod(period);
        List<Map<String, Object>> users = getNewUsersByTimePeriod(period);
        
        Set<String> allLabels = new HashSet<>();
        revenue.forEach(m -> allLabels.add(m.get("label").toString()));
        orders.forEach(m -> allLabels.add(m.get("label").toString()));
        users.forEach(m -> allLabels.add(m.get("label").toString()));
        
        Map<String, Map<String, Object>> combined = new LinkedHashMap<>();
        for (String label : allLabels.stream().sorted().collect(Collectors.toList())) {
            Map<String, Object> map = new HashMap<>();
            map.put("label", label);
            map.put("revenue", revenue.stream()
                .filter(m -> m.get("label").equals(label))
                .findFirst()
                .map(m -> m.get("value"))
                .orElse(0));
            map.put("orders", orders.stream()
                .filter(m -> m.get("label").equals(label))
                .findFirst()
                .map(m -> m.get("value"))
                .orElse(0));
            map.put("users", users.stream()
                .filter(m -> m.get("label").equals(label))
                .findFirst()
                .map(m -> m.get("value"))
                .orElse(0));
            combined.put(label, map);
        }
        
        return new ArrayList<>(combined.values());
    }

    @Override
    public List<Map<String, Object>> getTrendingMetrics(String period, LocalDate startDate, LocalDate endDate) {
        // For date range filtering, we'll use the period but filter the results
        // This is a simplified approach - in production you might want more sophisticated filtering
        List<Map<String, Object>> metrics = getTrendingMetrics(period);
        
        if (startDate != null && endDate != null) {
            // Filter results based on date range if needed
            // This is a basic implementation - you may need to adjust based on your label format
            // For now, return all metrics as date filtering would require parsing label format
            // In a production system, you'd want to parse the label and compare dates
            return metrics;
        }
        
        return metrics;
    }

    @Override
    public Map<String, Object> getPeriodComparison(String period) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime currentStart, currentEnd, previousStart, previousEnd;
        
        switch (period.toLowerCase()) {
            case "month":
                currentStart = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                currentEnd = now;
                previousStart = currentStart.minusMonths(1);
                previousEnd = currentStart.minusSeconds(1);
                break;
            case "year":
                currentStart = now.withDayOfYear(1).withHour(0).withMinute(0).withSecond(0);
                currentEnd = now;
                previousStart = currentStart.minusYears(1);
                previousEnd = currentStart.minusSeconds(1);
                break;
            default: // week
                int dayOfWeek = now.getDayOfWeek().getValue();
                currentStart = now.minusDays(dayOfWeek - 1).withHour(0).withMinute(0).withSecond(0);
                currentEnd = now;
                previousStart = currentStart.minusWeeks(1);
                previousEnd = currentStart.minusSeconds(1);
        }
        
        Map<String, Object> comparison = new HashMap<>();
        
        // Revenue comparison
        BigDecimal currentRevenue = getRevenueByDateRange(
            currentStart.toLocalDate(), currentEnd.toLocalDate());
        BigDecimal previousRevenue = getRevenueByDateRange(
            previousStart.toLocalDate(), previousEnd.toLocalDate());
        comparison.put("currentRevenue", currentRevenue.doubleValue());
        comparison.put("previousRevenue", previousRevenue.doubleValue());
        comparison.put("revenueChange", previousRevenue.compareTo(BigDecimal.ZERO) > 0
            ? currentRevenue.subtract(previousRevenue)
                .divide(previousRevenue, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).doubleValue()
            : 0);
        
        // Orders comparison
        String currentOrdersJpql = "SELECT COUNT(o) FROM Order o " +
                                   "WHERE o.orderDate >= :start AND o.orderDate <= :end";
        Query currentOrdersQuery = entityManager.createQuery(currentOrdersJpql);
        currentOrdersQuery.setParameter("start", currentStart);
        currentOrdersQuery.setParameter("end", currentEnd);
        long currentOrders = (Long) currentOrdersQuery.getSingleResult();
        
        Query previousOrdersQuery = entityManager.createQuery(currentOrdersJpql);
        previousOrdersQuery.setParameter("start", previousStart);
        previousOrdersQuery.setParameter("end", previousEnd);
        long previousOrders = (Long) previousOrdersQuery.getSingleResult();
        
        comparison.put("currentOrders", currentOrders);
        comparison.put("previousOrders", previousOrders);
        comparison.put("ordersChange", previousOrders > 0
            ? ((double)(currentOrders - previousOrders) / previousOrders) * 100
            : 0);
        
        return comparison;
    }
}
