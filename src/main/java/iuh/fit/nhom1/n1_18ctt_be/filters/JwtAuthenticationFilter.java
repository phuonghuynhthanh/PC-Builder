package iuh.fit.nhom1.n1_18ctt_be.filters;

import iuh.fit.nhom1.n1_18ctt_be.services.JwtService;
import iuh.fit.nhom1.n1_18ctt_be.services.TokenService;
import iuh.fit.nhom1.n1_18ctt_be.services.impl.CustomUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TokenService tokenService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        // Bỏ qua filter cho logout endpoint để tránh vấn đề access denied
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if ("/logout".equals(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Lấy token từ cookie (nếu có)
        final String jwt = getTokenFromCookie(request);

        // Nếu có token, kiểm tra và authenticate
        if (jwt != null && !jwt.isEmpty()) {
            try {
                // QUAN TRỌNG: Kiểm tra token đã bị revoked trong database TRƯỚC TIÊN
                // Đây là kiểm tra quan trọng nhất - nếu token đã revoked thì KHÔNG BAO GIỜ authenticate
                if (!tokenService.isTokenValidInDatabase(jwt)) {
                    // Token đã bị revoked hoặc không hợp lệ - clear authentication ngay lập tức
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }
                
                // Lớp 1: Stateless check - Kiểm tra chữ ký và expiration trong JWT payload
                String username = jwtService.extractUsername(jwt);

                if (username != null) {
                    // Clear authentication cũ trước (nếu có) để đảm bảo luôn kiểm tra lại
                    if (SecurityContextHolder.getContext().getAuthentication() != null) {
                        // Kiểm tra lại token trong DB trước khi giữ authentication
                        if (!tokenService.isTokenValidInDatabase(jwt)) {
                            SecurityContextHolder.clearContext();
                            filterChain.doFilter(request, response);
                            return;
                        }
                    }
                    
                    // Chỉ authenticate nếu chưa có authentication
                    if (SecurityContextHolder.getContext().getAuthentication() == null) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                        // Kiểm tra token hợp lệ (stateless)
                        if (jwtService.isTokenValid(jwt, userDetails)) {
                            // Lớp 2: Stateful check - Kiểm tra token trong database LẦN NỮA
                            // Đảm bảo token chưa bị revoked giữa các request
                            if (tokenService.isTokenValidInDatabase(jwt)) {
                                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                        userDetails,
                                        null,
                                        userDetails.getAuthorities());
                                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                                SecurityContextHolder.getContext().setAuthentication(authToken);
                            } else {
                                // Token đã bị revoked trong DB - clear authentication
                                SecurityContextHolder.clearContext();
                            }
                        } else {
                            // Token không hợp lệ về mặt JWT - clear authentication
                            SecurityContextHolder.clearContext();
                        }
                    }
                }
            } catch (Exception e) {
                // Log error và clear authentication để đảm bảo an toàn
                logger.error("JWT authentication failed: " + e.getMessage(), e);
                SecurityContextHolder.clearContext();
            }
        } else {
            // Không có token - clear authentication nếu có (để đảm bảo không còn authentication cũ)
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("jwt_token".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}
