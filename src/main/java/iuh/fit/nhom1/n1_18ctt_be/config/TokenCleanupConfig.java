package iuh.fit.nhom1.n1_18ctt_be.config;

import iuh.fit.nhom1.n1_18ctt_be.services.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TokenCleanupConfig {

    private final TokenService tokenService;

    /**
     * Scheduled task để xóa các token đã hết hạn khỏi database
     * Chạy mỗi ngày lúc 2:00 AM
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanExpiredTokens() {
        try {
            tokenService.cleanExpiredTokens();
            System.out.println("Expired tokens cleaned successfully at " + java.time.LocalDateTime.now());
        } catch (Exception e) {
            System.err.println("Error cleaning expired tokens: " + e.getMessage());
        }
    }
}
