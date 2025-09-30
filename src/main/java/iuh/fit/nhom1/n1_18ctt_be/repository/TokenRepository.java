package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Token;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {
    
    Optional<Token> findByToken(String token);
    
    @Query("SELECT t FROM Token t WHERE t.user.userId = :userId AND t.revoked = false AND t.expired = false AND t.expiresAt > :now")
    List<Token> findAllValidTokensByUser(@Param("userId") Long userId, @Param("now") LocalDateTime now);
    
    // Lấy TẤT CẢ token của user (kể cả đã expired hoặc revoked) để revoke khi logout
    @Query("SELECT t FROM Token t WHERE t.user.userId = :userId AND t.revoked = false")
    List<Token> findAllNonRevokedTokensByUser(@Param("userId") Long userId);
    
    @Modifying
    @Query("DELETE FROM Token t WHERE t.expired = true OR t.expiresAt < :now")
    void deleteAllExpiredTokens(@Param("now") LocalDateTime now);
}
