package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Supplier;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SupplierStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    Optional<Supplier> findBySupplierName(String supplierName);
    
    @Query("SELECT s FROM Supplier s " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "     LOWER(s.supplierName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(s.contactInfo) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:status IS NULL OR s.status = :status) " +
           "ORDER BY s.supplierId DESC")
    Page<Supplier> findWithFilters(
            @Param("search") String search,
            @Param("status") SupplierStatus status,
            Pageable pageable
    );
}