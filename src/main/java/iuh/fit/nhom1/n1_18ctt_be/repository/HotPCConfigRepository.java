package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfig;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface HotPCConfigRepository extends JpaRepository<HotPCConfig, Long> {
    Optional<HotPCConfig> findByConfigName(String configName);
    
    List<HotPCConfig> findByStatus(ConfigStatus status);
    
    @Query("SELECT h FROM HotPCConfig h WHERE " +
           "(:name IS NULL OR LOWER(h.configName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:minPrice IS NULL OR h.totalPrice >= :minPrice) AND " +
           "(:maxPrice IS NULL OR h.totalPrice <= :maxPrice) AND " +
           "(:status IS NULL OR h.status = :status) " +
           "ORDER BY h.configId ASC")
    List<HotPCConfig> findWithFilters(
            @Param("name") String name,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("status") ConfigStatus status
    );
    
    @Query("SELECT h FROM HotPCConfig h WHERE " +
           "(:name IS NULL OR LOWER(h.configName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:minPrice IS NULL OR h.totalPrice >= :minPrice) AND " +
           "(:maxPrice IS NULL OR h.totalPrice <= :maxPrice) AND " +
           "(:status IS NULL OR h.status = :status) " +
           "ORDER BY h.configId ASC")
    Page<HotPCConfig> findWithFilters(
            @Param("name") String name,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("status") ConfigStatus status,
            Pageable pageable
    );
    
    @Query("SELECT DISTINCT h FROM HotPCConfig h " +
           "WHERE " +
           "(:name IS NULL OR LOWER(h.configName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:cpuId IS NULL OR EXISTS (" +
           "    SELECT 1 FROM HotPCConfigDetail d " +
           "    JOIN d.product p " +
           "    JOIN p.category c " +
           "    WHERE d.hotPCConfig.configId = h.configId " +
           "    AND c.categoryName = 'Bộ vi xử lý (CPU)' " +
           "    AND p.productId = :cpuId" +
           ")) AND " +
           "(:minPrice IS NULL OR h.totalPrice >= :minPrice) AND " +
           "(:maxPrice IS NULL OR h.totalPrice <= :maxPrice) AND " +
           "(:status IS NULL OR h.status = :status) " +
           "ORDER BY h.configId ASC")
    List<HotPCConfig> findWithFiltersIncludingCPU(
            @Param("name") String name,
            @Param("cpuId") Long cpuId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("status") ConfigStatus status
    );
    
    @Query("SELECT DISTINCT h FROM HotPCConfig h " +
           "WHERE " +
           "(:name IS NULL OR LOWER(h.configName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:cpuId IS NULL OR EXISTS (" +
           "    SELECT 1 FROM HotPCConfigDetail d " +
           "    JOIN d.product p " +
           "    JOIN p.category c " +
           "    WHERE d.hotPCConfig.configId = h.configId " +
           "    AND c.categoryName = 'Bộ vi xử lý (CPU)' " +
           "    AND p.productId = :cpuId" +
           ")) AND " +
           "(:minPrice IS NULL OR h.totalPrice >= :minPrice) AND " +
           "(:maxPrice IS NULL OR h.totalPrice <= :maxPrice) AND " +
           "(:status IS NULL OR h.status = :status) " +
           "ORDER BY h.configId ASC")
    Page<HotPCConfig> findWithFiltersIncludingCPU(
            @Param("name") String name,
            @Param("cpuId") Long cpuId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("status") ConfigStatus status,
            Pageable pageable
    );
}