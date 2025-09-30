package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlip;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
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
public interface ImportSlipRepository extends JpaRepository<ImportSlip, Long> {
    
    @Query("SELECT DISTINCT is FROM ImportSlip is " +
           "LEFT JOIN FETCH is.admin " +
           "LEFT JOIN FETCH is.supplier " +
           "LEFT JOIN FETCH is.importSlipDetails isd " +
           "LEFT JOIN FETCH isd.product " +
           "ORDER BY is.importSlipId DESC")
    List<ImportSlip> findAllWithRelations();
    
    @Query("SELECT DISTINCT is FROM ImportSlip is " +
           "LEFT JOIN FETCH is.admin " +
           "LEFT JOIN FETCH is.supplier " +
           "LEFT JOIN FETCH is.importSlipDetails isd " +
           "LEFT JOIN FETCH isd.product " +
           "WHERE is.importSlipId = :id")
    Optional<ImportSlip> findByIdWithRelations(@Param("id") Long id);
    
    @Query("SELECT DISTINCT is FROM ImportSlip is " +
           "LEFT JOIN FETCH is.admin " +
           "LEFT JOIN FETCH is.supplier " +
           "LEFT JOIN FETCH is.importSlipDetails isd " +
           "LEFT JOIN FETCH isd.product " +
           "WHERE is.status = :status " +
           "ORDER BY is.importSlipId DESC")
    List<ImportSlip> findByStatus(@Param("status") SlipStatus status);
    
    // Thống kê: Số phiếu nhập đang chờ xử lý (không ở trạng thái COMPLETED hoặc CANCELLED)
    @Query("SELECT COUNT(is) FROM ImportSlip is " +
           "WHERE is.status NOT IN :finalStatuses")
    long countPendingImportSlips(@Param("finalStatuses") List<SlipStatus> finalStatuses);
    
    @Query("SELECT DISTINCT is FROM ImportSlip is " +
           "LEFT JOIN FETCH is.admin " +
           "LEFT JOIN FETCH is.supplier " +
           "LEFT JOIN FETCH is.importSlipDetails isd " +
           "LEFT JOIN FETCH isd.product " +
           "WHERE (:startDate IS NULL OR is.importDate >= :startDate) " +
           "AND (:endDate IS NULL OR is.importDate <= :endDate) " +
           "AND (:supplierSearch IS NULL OR :supplierSearch = '' OR " +
           "     LOWER(is.supplier.supplierName) LIKE LOWER(CONCAT('%', :supplierSearch, '%')) OR " +
           "     LOWER(is.supplier.contactInfo) LIKE LOWER(CONCAT('%', :supplierSearch, '%'))) " +
           "AND (:adminId IS NULL OR is.admin.userId = :adminId) " +
           "AND (:minAmount IS NULL OR is.totalPrice >= :minAmount) " +
           "AND (:maxAmount IS NULL OR is.totalPrice <= :maxAmount) " +
           "AND (:status IS NULL OR is.status = :status) " +
           "ORDER BY is.importSlipId DESC")
    List<ImportSlip> findWithFilters(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("supplierSearch") String supplierSearch,
            @Param("adminId") Long adminId,
            @Param("minAmount") BigDecimal minAmount,
            @Param("maxAmount") BigDecimal maxAmount,
            @Param("status") SlipStatus status
    );
    
    // Pagination version - không dùng FETCH để tránh lỗi với pagination
    @Query("SELECT is FROM ImportSlip is " +
           "WHERE (:startDate IS NULL OR is.importDate >= :startDate) " +
           "AND (:endDate IS NULL OR is.importDate <= :endDate) " +
           "AND (:supplierSearch IS NULL OR :supplierSearch = '' OR " +
           "     LOWER(is.supplier.supplierName) LIKE LOWER(CONCAT('%', :supplierSearch, '%')) OR " +
           "     LOWER(is.supplier.contactInfo) LIKE LOWER(CONCAT('%', :supplierSearch, '%'))) " +
           "AND (:adminId IS NULL OR is.admin.userId = :adminId) " +
           "AND (:minAmount IS NULL OR is.totalPrice >= :minAmount) " +
           "AND (:maxAmount IS NULL OR is.totalPrice <= :maxAmount) " +
           "AND (:status IS NULL OR is.status = :status) " +
           "ORDER BY is.importSlipId DESC")
    Page<ImportSlip> findWithFiltersPageable(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("supplierSearch") String supplierSearch,
            @Param("adminId") Long adminId,
            @Param("minAmount") BigDecimal minAmount,
            @Param("maxAmount") BigDecimal maxAmount,
            @Param("status") SlipStatus status,
            Pageable pageable
    );
}