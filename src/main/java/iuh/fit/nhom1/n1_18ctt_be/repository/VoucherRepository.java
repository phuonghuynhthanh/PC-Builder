package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface VoucherRepository extends JpaRepository<Voucher, Long> {
    Optional<Voucher> findByCode(String code);
    
    @Query("SELECT v FROM Voucher v " +
           "WHERE (:code IS NULL OR :code = '' OR LOWER(v.code) LIKE LOWER(CONCAT('%', :code, '%'))) " +
           "AND (:discountType IS NULL OR v.discountType = :discountType) " +
           "AND (:status IS NULL OR v.status = :status) " +
           "AND (:maxMinimumOrderValue IS NULL OR v.minimumOrderValue IS NULL OR v.minimumOrderValue < :maxMinimumOrderValue) " +
           "AND (:maxUsageLimit IS NULL OR v.usageLimit < :maxUsageLimit) " +
           "AND (:startDate IS NULL OR v.startDate >= :startDate) " +
           "AND (:endDate IS NULL OR v.endDate <= :endDate) " +
           "ORDER BY v.voucherId DESC")
    Page<Voucher> findWithFilters(
            @Param("code") String code,
            @Param("discountType") VoucherType discountType,
            @Param("status") VoucherStatus status,
            @Param("maxMinimumOrderValue") BigDecimal maxMinimumOrderValue,
            @Param("maxUsageLimit") Integer maxUsageLimit,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );
}