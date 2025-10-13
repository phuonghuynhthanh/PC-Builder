package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.Token;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.repository.TokenRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.JwtService;
import iuh.fit.nhom1.n1_18ctt_be.services.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final TokenRepository tokenRepository;
    private final JwtService jwtService;

    @Override
    @Transactional
    public void saveUserToken(User user, String jwtToken) {
        Date expirationDate = jwtService.extractExpiration(jwtToken);
        LocalDateTime expiresAt = expirationDate.toInstant()
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDateTime();

        Token token = Token.builder()
                .token(jwtToken)
                .user(user)
                .revoked(false)
                .expired(false)
                .tokenType("BEARER")
                .expiresAt(expiresAt)
                .build();

        tokenRepository.save(token);
    }

    @Override
    @Transactional
    public void revokeToken(String token) {
        Optional<Token> tokenOptional = tokenRepository.findByToken(token);
        if (tokenOptional.isPresent()) {
            Token tokenEntity = tokenOptional.get();
            tokenEntity.setRevoked(true);
            tokenEntity.setExpired(true);
            tokenRepository.save(tokenEntity);
            System.out.println("Token revoked successfully. Token ID: " + tokenEntity.getTokenId());
        } else {
            System.out.println("Warning: Token not found in database during revocation. Token: " + (token != null ? token.substring(0, Math.min(20, token.length())) + "..." : "null"));
        }
    }

    @Override
    @Transactional
    public void revokeAllUserTokens(User user) {
        // Revoke TẤT CẢ token của user (kể cả đã expired nhưng chưa revoked)
        // Để đảm bảo khi logout, tất cả token đều bị revoked
        List<Token> allNonRevokedTokens = tokenRepository.findAllNonRevokedTokensByUser(user.getUserId());
        if (!allNonRevokedTokens.isEmpty()) {
            allNonRevokedTokens.forEach(token -> {
                token.setRevoked(true);
                token.setExpired(true);
            });
            tokenRepository.saveAll(allNonRevokedTokens);
            System.out.println("Revoked " + allNonRevokedTokens.size() + " tokens for user ID: " + user.getUserId());
        } else {
            System.out.println("No non-revoked tokens found for user ID: " + user.getUserId());
        }
    }

    @Override
    public boolean isTokenValidInDatabase(String token) {
        Optional<Token> tokenOptional = tokenRepository.findByToken(token);
        if (tokenOptional.isEmpty()) {
            return false;
        }

        Token tokenEntity = tokenOptional.get();
        LocalDateTime now = LocalDateTime.now();

        // Kiểm tra token chưa bị revoked và chưa expired
        return !tokenEntity.getRevoked() 
                && !tokenEntity.getExpired() 
                && tokenEntity.getExpiresAt().isAfter(now);
    }

    @Override
    @Transactional
    public void cleanExpiredTokens() {
        tokenRepository.deleteAllExpiredTokens(LocalDateTime.now());
    }
}
