package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.User;

public interface TokenService {
    void saveUserToken(User user, String jwtToken);
    void revokeToken(String token);
    void revokeAllUserTokens(User user);
    boolean isTokenValidInDatabase(String token);
    void cleanExpiredTokens();
}
