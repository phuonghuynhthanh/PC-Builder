package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    
    Optional<User> findByPhoneNumber(String phoneNumber);
    
    // Thống kê: Số người dùng mới tháng này
    @Query("SELECT COUNT(u) FROM User u " +
           "WHERE YEAR(u.createdAt) = YEAR(:startDate) " +
           "AND MONTH(u.createdAt) = MONTH(:startDate)")
    long countNewUsersThisMonth(@Param("startDate") LocalDateTime startDate);
    
    // Thống kê: Số người dùng mới tháng trước
    @Query("SELECT COUNT(u) FROM User u " +
           "WHERE YEAR(u.createdAt) = YEAR(:lastMonthStart) " +
           "AND MONTH(u.createdAt) = MONTH(:lastMonthStart)")
    long countNewUsersLastMonth(@Param("lastMonthStart") LocalDateTime lastMonthStart);
    
    // Tìm kiếm và lọc người dùng (List - giữ lại để tương thích)
    @Query("SELECT DISTINCT u FROM User u " +
           "LEFT JOIN FETCH u.role " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "     LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(u.phoneNumber) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:roleId IS NULL OR u.role.roleId = :roleId) " +
           "AND (:status IS NULL OR u.status = :status) " +
           "ORDER BY u.userId DESC")
    List<User> findWithFilters(
            @Param("search") String search,
            @Param("roleId") Long roleId,
            @Param("status") UserStatus status
    );
    
    // Tìm kiếm và lọc người dùng với pagination (không dùng FETCH để tránh lỗi pagination)
    @Query("SELECT DISTINCT u FROM User u " +
           "LEFT JOIN u.role " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "     LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(u.phoneNumber) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:roleId IS NULL OR u.role.roleId = :roleId) " +
           "AND (:status IS NULL OR u.status = :status) " +
           "ORDER BY u.userId DESC")
    Page<User> findWithFilters(
            @Param("search") String search,
            @Param("roleId") Long roleId,
            @Param("status") UserStatus status,
            Pageable pageable
    );
}