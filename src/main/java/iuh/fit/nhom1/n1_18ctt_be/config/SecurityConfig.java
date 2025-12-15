package iuh.fit.nhom1.n1_18ctt_be.config;

import iuh.fit.nhom1.n1_18ctt_be.filters.JwtAuthenticationFilter;
import iuh.fit.nhom1.n1_18ctt_be.services.impl.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        // Public routes
                        .requestMatchers("/", "/home", "/register", "/static/**", "/css/**", "/js/**", "/images/**", "/fonts/**", "/access-denied").permitAll()
                        // Public product and config detail pages
                        .requestMatchers("/product/**", "/config/**", "/products", "/configs").permitAll()
                        // Sepay API routes - public for webhook and QR generation
                        .requestMatchers("/api/sepay/**").permitAll()
                        // Sepay payment page
                        .requestMatchers("/sepay/payment").permitAll()
                        // Chat AI API routes - public for both logged-in and non-logged-in users
                        .requestMatchers("/api/chat/**").permitAll()
                        // Login and logout endpoints
                        .requestMatchers("/login", "/logout").permitAll()
                        // Access denied page
                        .requestMatchers("/access-denied").permitAll()
                        // Admin routes
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // Employee routes
                        .requestMatchers("/employee/**").hasRole("EMPLOYEE")
                        // User routes - only for CUSTOMER role
                        .requestMatchers("/user/**").hasRole("CUSTOMER")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedHandler(new AccessDeniedHandler() {
                            @Override
                            public void handle(HttpServletRequest request, HttpServletResponse response,
                                             org.springframework.security.access.AccessDeniedException accessDeniedException)
                                    throws IOException {
                                response.sendRedirect(request.getContextPath() + "/access-denied");
                            }
                        })
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.sendRedirect(request.getContextPath() +"/login"); 
                        })
                )
                // Tắt logout handler mặc định của Spring Security để sử dụng custom controller
                .logout(logout -> logout.disable())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .userDetailsService(customUserDetailsService);

        return http.build();
    }
}
