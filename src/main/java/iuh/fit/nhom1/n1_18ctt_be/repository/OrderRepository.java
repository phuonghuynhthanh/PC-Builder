package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.user " +
           "LEFT JOIN FETCH o.voucher " +
           "LEFT JOIN FETCH o.orderDetails od " +
           "LEFT JOIN FETCH od.product " +
           "ORDER BY o.orderId DESC")
    List<Order> findAllWithRelations();
    
    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.user " +
           "LEFT JOIN FETCH o.voucher " +
           "LEFT JOIN FETCH o.orderDetails od " +
           "LEFT JOIN FETCH od.product " +
           "WHERE o.orderId = :id")
    Optional<Order> findByIdWithRelations(@Param("id") Long id);
    
    // Thống kê: Tổng số đơn hàng
    @Query("SELECT COUNT(o) FROM Order o")
    long countAllOrders();
    
    // Thống kê: Doanh thu tháng này (đơn đã hoàn thành hoặc đã thanh toán)
    @Query("SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o " +
           "WHERE YEAR(o.orderDate) = YEAR(:startDate) " +
           "AND MONTH(o.orderDate) = MONTH(:startDate) " +
           "AND o.status IN :statuses")
    BigDecimal getMonthlyRevenue(@Param("startDate") LocalDateTime startDate, 
                                 @Param("statuses") List<OrderStatus> statuses);
    
    // Thống kê: Số đơn hàng đang chờ xử lý
    @Query("SELECT COUNT(o) FROM Order o " +
           "WHERE o.status IN :statuses")
    long countPendingOrders(@Param("statuses") List<OrderStatus> statuses);
    
    // Thống kê: Số đơn hàng tháng này
    @Query("SELECT COUNT(o) FROM Order o " +
           "WHERE YEAR(o.orderDate) = YEAR(:startDate) " +
           "AND MONTH(o.orderDate) = MONTH(:startDate)")
    long countOrdersThisMonth(@Param("startDate") LocalDateTime startDate);
    
    // Thống kê: Số đơn hàng tháng trước
    @Query("SELECT COUNT(o) FROM Order o " +
           "WHERE YEAR(o.orderDate) = YEAR(:lastMonthStart) " +
           "AND MONTH(o.orderDate) = MONTH(:lastMonthStart)")
    long countOrdersLastMonth(@Param("lastMonthStart") LocalDateTime lastMonthStart);
    
    // Thống kê: Doanh thu tháng trước
    @Query("SELECT COALESCE(SUM(o.totalPrice), 0) FROM Order o " +
           "WHERE YEAR(o.orderDate) = YEAR(:lastMonthStart) " +
           "AND MONTH(o.orderDate) = MONTH(:lastMonthStart) " +
           "AND o.status IN :statuses")
    BigDecimal getLastMonthRevenue(@Param("lastMonthStart") LocalDateTime lastMonthStart, 
                                   @Param("statuses") List<OrderStatus> statuses);
    
    // Tìm đơn hàng theo user, sắp xếp theo ngày đặt giảm dần
    List<Order> findByUserOrderByOrderDateDesc(User user);
    
    // Filter orders với các tiêu chí (không pagination - giữ lại cho tương thích)
    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.user u " +
           "LEFT JOIN FETCH o.voucher " +
           "LEFT JOIN FETCH o.orderDetails od " +
           "LEFT JOIN FETCH od.product " +
           "WHERE (:startDate IS NULL OR DATE(o.orderDate) >= :startDate) " +
           "AND (:endDate IS NULL OR DATE(o.orderDate) <= :endDate) " +
           "AND (:minPrice IS NULL OR o.totalPrice >= :minPrice) " +
           "AND (:maxPrice IS NULL OR o.totalPrice <= :maxPrice) " +
           "AND (:status IS NULL OR o.status = :status) " +
           "AND (:orderType IS NULL OR o.orderType = :orderType) " +
           "AND (:nameSearch IS NULL OR LOWER(o.recipientName) LIKE LOWER(CONCAT('%', :nameSearch, '%')) " +
           "     OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :nameSearch, '%')) " +
           "     OR LOWER(u.email) LIKE LOWER(CONCAT('%', :nameSearch, '%'))) " +
           "ORDER BY o.orderId DESC")
    List<Order> findOrdersWithFilters(
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("status") OrderStatus status,
            @Param("orderType") OrderType orderType,
            @Param("nameSearch") String nameSearch
    );
    
    // Filter orders với pagination
    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN o.user u " +
           "WHERE (:startDate IS NULL OR DATE(o.orderDate) >= :startDate) " +
           "AND (:endDate IS NULL OR DATE(o.orderDate) <= :endDate) " +
           "AND (:minPrice IS NULL OR o.totalPrice >= :minPrice) " +
           "AND (:maxPrice IS NULL OR o.totalPrice <= :maxPrice) " +
           "AND (:status IS NULL OR o.status = :status) " +
           "AND (:orderType IS NULL OR o.orderType = :orderType) " +
           "AND (:nameSearch IS NULL OR LOWER(o.recipientName) LIKE LOWER(CONCAT('%', :nameSearch, '%')) " +
           "     OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :nameSearch, '%')) " +
           "     OR LOWER(u.email) LIKE LOWER(CONCAT('%', :nameSearch, '%'))) " +
           "ORDER BY o.orderId DESC")
    Page<Order> findOrdersWithFiltersPageable(
            @Param("startDate") java.time.LocalDate startDate,
            @Param("endDate") java.time.LocalDate endDate,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("status") OrderStatus status,
            @Param("orderType") OrderType orderType,
            @Param("nameSearch") String nameSearch,
            Pageable pageable
    );
    
    // Tất cả orders với pagination
    Page<Order> findAllByOrderByOrderIdDesc(Pageable pageable);
}