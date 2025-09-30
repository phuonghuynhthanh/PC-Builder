package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Category;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.CategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByCategoryName(String categoryName);
    
    List<Category> findByStatus(CategoryStatus status);
    
    List<Category> findByCategoryNameContainingIgnoreCase(String categoryName);
    
    List<Category> findByStatusAndCategoryNameContainingIgnoreCase(CategoryStatus status, String categoryName);
    
    // Pageable methods
    Page<Category> findByStatus(CategoryStatus status, Pageable pageable);
    
    Page<Category> findByCategoryNameContainingIgnoreCase(String categoryName, Pageable pageable);
    
    Page<Category> findByStatusAndCategoryNameContainingIgnoreCase(CategoryStatus status, String categoryName, Pageable pageable);
    
    // Filter categories với pagination
    @Query("SELECT c FROM Category c WHERE " +
           "(:status IS NULL OR c.status = :status) AND " +
           "(:searchKeyword IS NULL OR LOWER(c.categoryName) LIKE LOWER(CONCAT('%', :searchKeyword, '%'))) " +
           "ORDER BY c.categoryId ASC")
    Page<Category> findWithFilters(
            @Param("status") CategoryStatus status,
            @Param("searchKeyword") String searchKeyword,
            Pageable pageable
    );
}