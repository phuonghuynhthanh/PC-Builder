package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Category;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.CategoryStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySku(String sku);

    List<Product> findByCategoryAndStatus(Category category, ProductStatus status);
    
    List<Product> findByStatus(ProductStatus status);
    
    Page<Product> findByStatus(ProductStatus status, Pageable pageable);
    
    Page<Product> findByStatusAndCategory_Status(ProductStatus status, CategoryStatus categoryStatus, Pageable pageable);
    
    // Thống kê: Tổng số sản phẩm tồn kho
    @Query("SELECT COALESCE(SUM(p.stockQuantity), 0) FROM Product p")
    long getTotalStockQuantity();
    
    // Lấy các giá trị unique cho PC Builder attributes
    @Query("SELECT DISTINCT p.socket FROM Product p WHERE p.socket IS NOT NULL ORDER BY p.socket")
    List<String> findDistinctSockets();
    
    @Query("SELECT DISTINCT p.memoryType FROM Product p WHERE p.memoryType IS NOT NULL ORDER BY p.memoryType")
    List<String> findDistinctMemoryTypes();
    
    @Query("SELECT DISTINCT p.storageInterface FROM Product p WHERE p.storageInterface IS NOT NULL ORDER BY p.storageInterface")
    List<String> findDistinctStorageInterfaces();
    
    @Query("SELECT DISTINCT p.m2Slots FROM Product p WHERE p.m2Slots IS NOT NULL ORDER BY p.m2Slots")
    List<Integer> findDistinctM2Slots();
    
    @Query("SELECT DISTINCT p.sataPorts FROM Product p WHERE p.sataPorts IS NOT NULL ORDER BY p.sataPorts")
    List<Integer> findDistinctSataPorts();
    
    // Filter products với pagination
    @Query("SELECT p FROM Product p WHERE " +
           "(:categoryId IS NULL OR p.category.categoryId = :categoryId) AND " +
           "(:productName IS NULL OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) AND " +
           "(:maxStockQuantity IS NULL OR p.stockQuantity < :maxStockQuantity) AND " +
           "(:status IS NULL OR p.status = :status) " +
           "ORDER BY p.productId ASC")
    Page<Product> findWithFilters(
            @Param("categoryId") Long categoryId,
            @Param("productName") String productName,
            @Param("maxStockQuantity") Integer maxStockQuantity,
            @Param("status") ProductStatus status,
            Pageable pageable
    );
    
    // Filter products với khoảng giá (cho user) - có phân trang
    @Query("SELECT DISTINCT p FROM Product p " +
           "LEFT JOIN ProductPrice pp ON pp.product = p AND pp.endDate IS NULL " +
           "WHERE p.status = :status " +
           "AND p.category.status = :categoryStatus " +
           "AND (:categoryId IS NULL OR p.category.categoryId = :categoryId) " +
           "AND (:productName IS NULL OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) " +
           "AND ((:minPrice IS NULL AND :maxPrice IS NULL) OR pp.price IS NOT NULL) " +
           "AND (:minPrice IS NULL OR pp.price >= :minPrice) " +
           "AND (:maxPrice IS NULL OR pp.price <= :maxPrice) " +
           "ORDER BY p.productId ASC")
    Page<Product> findActiveProductsWithFilters(
            @Param("status") ProductStatus status,
            @Param("categoryStatus") CategoryStatus categoryStatus,
            @Param("categoryId") Long categoryId,
            @Param("productName") String productName,
            @Param("minPrice") java.math.BigDecimal minPrice,
            @Param("maxPrice") java.math.BigDecimal maxPrice,
            Pageable pageable
    );
}