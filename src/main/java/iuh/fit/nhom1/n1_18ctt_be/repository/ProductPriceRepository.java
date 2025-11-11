package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductPriceRepository extends JpaRepository<ProductPrice, Long> {
    /**
     * Tìm giá hiện tại của sản phẩm (endDate = null)
     */
    Optional<ProductPrice> findFirstByProductAndEndDateIsNullOrderByStartDateDesc(Product product);
    
    /**
     * Lấy toàn bộ lịch sử giá của sản phẩm, sắp xếp theo thời gian bắt đầu giảm dần
     */
    List<ProductPrice> findByProductOrderByStartDateDesc(Product product);
    
    /**
     * Lấy lịch sử giá của sản phẩm trong khoảng thời gian
     */
    @Query("SELECT pp FROM ProductPrice pp WHERE pp.product = :product " +
           "AND ((pp.startDate BETWEEN :startDate AND :endDate) " +
           "OR (pp.endDate BETWEEN :startDate AND :endDate) " +
           "OR (pp.startDate <= :startDate AND (pp.endDate IS NULL OR pp.endDate >= :endDate))) " +
           "ORDER BY pp.startDate DESC")
    List<ProductPrice> findByProductAndDateRange(
            @Param("product") Product product,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
    
    /**
     * Lấy giá của sản phẩm tại một thời điểm cụ thể
     */
    @Query("SELECT pp FROM ProductPrice pp WHERE pp.product = :product " +
           "AND pp.startDate <= :dateTime " +
           "AND (pp.endDate IS NULL OR pp.endDate >= :dateTime) " +
           "ORDER BY pp.startDate DESC")
    Optional<ProductPrice> findPriceAtDateTime(
            @Param("product") Product product,
            @Param("dateTime") LocalDateTime dateTime
    );
    
    /**
     * Đếm số lần thay đổi giá của sản phẩm
     */
    long countByProduct(Product product);
    
    /**
     * Lấy giá đầu tiên (giá ban đầu) của sản phẩm
     */
    Optional<ProductPrice> findFirstByProductOrderByStartDateAsc(Product product);
    
    /**
     * Lấy giá cao nhất của sản phẩm
     */
    Optional<ProductPrice> findFirstByProductOrderByPriceDesc(Product product);
    
    /**
     * Lấy giá thấp nhất của sản phẩm
     */
    Optional<ProductPrice> findFirstByProductOrderByPriceAsc(Product product);
}