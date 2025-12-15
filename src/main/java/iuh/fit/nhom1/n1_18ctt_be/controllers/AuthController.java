package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.Role;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.RoleRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import iuh.fit.nhom1.n1_18ctt_be.services.JwtService;
import iuh.fit.nhom1.n1_18ctt_be.services.TokenService;
import iuh.fit.nhom1.n1_18ctt_be.services.impl.CustomUserDetailsService;
import iuh.fit.nhom1.n1_18ctt_be.services.impl.UserServiceImpl;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenService tokenService;
    private final CustomUserDetailsService userDetailsService;
    private final CartService cartService;

    @GetMapping("/login")
    public String showLoginForm(@RequestParam(value = "error", required = false) String error,
                                    @RequestParam(value = "logout", required = false) String logout,
                                    Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Email hoặc mật khẩu không đúng.");
        }
        
        if (logout != null) {
            model.addAttribute("logoutMessage", "Bạn đã đăng xuất thành công.");
        }
        
        model.addAttribute("pageTitle", "Đăng nhập");
        return "user/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam("username") String username,
                       @RequestParam("password") String password,
                       HttpServletRequest request,
                       HttpServletResponse response,
                       RedirectAttributes redirectAttributes) {
        try {
            // Xác thực user bằng email hoặc phone
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            User user = (User) userDetails;
            
            // Kiểm tra mật khẩu
            if (!passwordEncoder.matches(password, user.getPasswordHash())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Email hoặc mật khẩu không đúng.");
                return "redirect:/login?error=true";
            }
            
            // Kiểm tra trạng thái user
            if (!user.isEnabled()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Tài khoản của bạn đã bị vô hiệu hóa.");
                return "redirect:/login?error=true";
            }
            
            // Revoke tất cả token cũ của user (đăng xuất các session cũ)
            tokenService.revokeAllUserTokens(user);
            
            // Tạo JWT token mới
            String jwtToken = jwtService.generateToken(user);
            
            // Lưu token mới vào database
            tokenService.saveUserToken(user, jwtToken);
            
            // Set HttpOnly cookie
            Cookie jwtCookie = new Cookie("jwt_token", jwtToken);
            jwtCookie.setHttpOnly(true);
            jwtCookie.setSecure(request.isSecure());
            jwtCookie.setAttribute("SameSite", "Lax");
            jwtCookie.setPath("/");
            jwtCookie.setMaxAge(3600); // 1 giờ
            response.addCookie(jwtCookie);
            
            // Set SecurityContext để Spring Security nhận diện user đã authenticated
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities());
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
            
            // Migrate session cart to database if user is a customer
            HttpSession session = request.getSession(false);
            if (session != null && user != null) {
                try {
                    cartService.migrateSessionCartToDatabase(user, session);
                } catch (Exception e) {
                    System.err.println("Error migrating cart: " + e.getMessage());
                }
            }
            
            // Redirect theo role - kiểm tra trực tiếp role để đảm bảo an toàn
            if (user.getRole() != null && user.getRole().getRoleName() == RoleType.ADMIN) {
                return "redirect:/admin/reports/dashboard";
            } else if (user.getRole() != null && user.getRole().getRoleName() == RoleType.EMPLOYEE) {
                return "redirect:/employee/importslips";
            } else {
                return "redirect:/home";
            }
            
        } catch (Exception e) {
            // Log lỗi chi tiết để debug
            System.err.println("Login error: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Email hoặc mật khẩu không đúng.");
            return "redirect:/login?error=true";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request,
                         HttpServletResponse response,
                         RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal User currentUser) {
        System.out.println("=== LOGOUT START ===");
        System.out.println("Logout: Request URI = " + request.getRequestURI());
        System.out.println("Logout: Request Method = " + request.getMethod());
        System.out.println("Logout: Context Path = " + request.getContextPath());
        try {
            // Lấy user từ @AuthenticationPrincipal (tương tự như các controller khác)
            System.out.println("Logout: Checking @AuthenticationPrincipal - currentUser=" + (currentUser != null ? "NOT NULL" : "NULL"));
            if (currentUser != null) {
                System.out.println("Logout: User from @AuthenticationPrincipal - userId=" + currentUser.getUserId() + ", email=" + currentUser.getEmail());
            }
            
            // Nếu không có user từ annotation, lấy từ token (fallback)
            if (currentUser == null) {
                System.out.println("Logout: No user from @AuthenticationPrincipal, trying to get from token...");
                Cookie[] cookies = request.getCookies();
                String jwtToken = null;
                if (cookies != null) {
                    System.out.println("Logout: Found " + cookies.length + " cookies");
                    for (Cookie cookie : cookies) {
                        if ("jwt_token".equals(cookie.getName())) {
                            jwtToken = cookie.getValue();
                            System.out.println("Logout: Found jwt_token cookie, length=" + (jwtToken != null ? jwtToken.length() : 0));
                            break;
                        }
                    }
                } else {
                    System.out.println("Logout: No cookies found");
                }
                
                // Lấy user từ token nếu có (tương tự như login lấy user từ username)
                if (jwtToken != null && !jwtToken.isEmpty()) {
                    try {
                        System.out.println("Logout: Extracting username from token...");
                        String username = jwtService.extractUsername(jwtToken);
                        System.out.println("Logout: Extracted username=" + username);
                        if (username != null) {
                            System.out.println("Logout: Loading user from database with username=" + username);
                            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                            currentUser = (User) userDetails;
                            System.out.println("Logout: User loaded from database - userId=" + (currentUser != null ? currentUser.getUserId() : "NULL") + ", email=" + (currentUser != null ? currentUser.getEmail() : "NULL"));
                        } else {
                            System.out.println("Logout: Username is NULL, cannot load user");
                        }
                    } catch (Exception e) {
                        System.err.println("Logout: Error extracting user from token - " + e.getMessage());
                        e.printStackTrace();
                    }
                } else {
                    System.out.println("Logout: No jwt_token found in cookies");
                }
            }
            
            // Revoke tất cả token cũ của user (tương tự như login: revokeAllUserTokens)
            System.out.println("Logout: Final check - currentUser=" + (currentUser != null ? "NOT NULL" : "NULL"));
            if (currentUser != null) {
                System.out.println("Logout: currentUser.getUserId()=" + currentUser.getUserId());
            }
            
            if (currentUser != null && currentUser.getUserId() != null) {
                System.out.println("Logout: Revoking all tokens for user ID: " + currentUser.getUserId());
                try {
                    tokenService.revokeAllUserTokens(currentUser);
                    System.out.println("Logout: SUCCESS - All tokens revoked for user ID: " + currentUser.getUserId());
                } catch (Exception e) {
                    System.err.println("Logout: ERROR revoking tokens - " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.err.println("Logout: FAILED - Cannot get user ID!");
                System.err.println("  - currentUser is null: " + (currentUser == null));
                if (currentUser != null) {
                    System.err.println("  - currentUser.getUserId() is null: " + (currentUser.getUserId() == null));
                }
            }
            
            // Revoke token hiện tại từ cookie (nếu có) để đảm bảo
            System.out.println("Logout: Revoking current token from cookie...");
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if ("jwt_token".equals(cookie.getName())) {
                        String jwtToken = cookie.getValue();
                        if (jwtToken != null && !jwtToken.isEmpty()) {
                            try {
                                tokenService.revokeToken(jwtToken);
                                System.out.println("Logout: Current token from cookie also revoked");
                            } catch (Exception e) {
                                System.err.println("Logout: Error revoking current token - " + e.getMessage());
                            }
                        }
                        break;
                    }
                }
            }
            
            // Clear SecurityContext TRƯỚC KHI xóa cookie
            System.out.println("Logout: Clearing SecurityContext...");
            SecurityContextHolder.clearContext();
            
            // Xóa TẤT CẢ cookie có thể - đảm bảo xóa hoàn toàn
            // Xóa cookie với path="/"
            Cookie jwtCookie = new Cookie("jwt_token", "");
            jwtCookie.setHttpOnly(true);
            jwtCookie.setSecure(request.isSecure());
            jwtCookie.setAttribute("SameSite", "Lax");
            jwtCookie.setPath("/");
            jwtCookie.setMaxAge(0);
            response.addCookie(jwtCookie);
            
            // Xóa cookie với path cụ thể nếu có
            Cookie jwtCookieRoot = new Cookie("jwt_token", "");
            jwtCookieRoot.setHttpOnly(true);
            jwtCookieRoot.setSecure(request.isSecure());
            jwtCookieRoot.setAttribute("SameSite", "Lax");
            jwtCookieRoot.setPath(request.getContextPath() + "/");
            jwtCookieRoot.setMaxAge(0);
            response.addCookie(jwtCookieRoot);
            
            // Xóa tất cả cookie jwt_token có thể có
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if ("jwt_token".equals(cookie.getName())) {
                        Cookie deleteCookie = new Cookie("jwt_token", "");
                        deleteCookie.setHttpOnly(true);
                        deleteCookie.setSecure(request.isSecure());
                        deleteCookie.setAttribute("SameSite", "Lax");
                        deleteCookie.setPath(cookie.getPath() != null ? cookie.getPath() : "/");
                        deleteCookie.setMaxAge(0);
                        if (cookie.getDomain() != null) {
                            deleteCookie.setDomain(cookie.getDomain());
                        }
                        response.addCookie(deleteCookie);
                    }
                }
            }
            
            // Clear session cart data if exists
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.removeAttribute("cart");
                session.removeAttribute("cartItemCount");
                session.invalidate();
            }
            
            System.out.println("=== LOGOUT SUCCESS ===");
            return "redirect:/login?logout=true";
            
        } catch (Exception e) {
            System.err.println("=== LOGOUT ERROR ===");
            System.err.println("Error during logout: " + e.getMessage());
            e.printStackTrace();
            // Vẫn clear SecurityContext ngay cả khi có lỗi
            SecurityContextHolder.clearContext();
            System.out.println("=== LOGOUT END (with error) ===");
            return "redirect:/login?logout=true";
        }
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("pageTitle", "Truy cập bị từ chối");
        return "access-denied";
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("pageTitle", "Đăng ký");
        return "user/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute("user") User user,
                           @RequestParam("confirmPassword") String confirmPassword,
                           BindingResult bindingResult,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        
        // Validation
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            model.addAttribute("errorMessage", "Email không được để trống.");
            return "user/register";
        }
        
        if (user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty()) {
            model.addAttribute("errorMessage", "Mật khẩu không được để trống.");
            return "user/register";
        }
        
        if (!user.getPasswordHash().equals(confirmPassword)) {
            model.addAttribute("errorMessage", "Mật khẩu xác nhận không khớp.");
            return "user/register";
        }
        
        if (user.getPasswordHash().length() < 6) {
            model.addAttribute("errorMessage", "Mật khẩu phải có ít nhất 6 ký tự.");
            return "user/register";
        }
        
        // Kiểm tra email đã tồn tại (trừ khi là guest user)
        Optional<User> existingUserByEmail = userRepository.findByEmail(user.getEmail());
        if (existingUserByEmail.isPresent()) {
            User existingUser = existingUserByEmail.get();
            // Nếu user này không phải là guest user (có password thật), thì không cho đăng ký
            if (!UserServiceImpl.isGuestUser(existingUser)) {
                model.addAttribute("errorMessage", "Email này đã được sử dụng. Vui lòng chọn email khác.");
                return "user/register";
            }
        }
        
        // Kiểm tra số điện thoại đã tồn tại
        Optional<User> existingUserByPhone = Optional.empty();
        if (user.getPhoneNumber() != null && !user.getPhoneNumber().trim().isEmpty()) {
            existingUserByPhone = userRepository.findByPhoneNumber(user.getPhoneNumber());
        }
        
        // Lấy role CUSTOMER
        Optional<Role> customerRole = roleRepository.findByRoleName(RoleType.CUSTOMER);
        if (customerRole.isEmpty()) {
            model.addAttribute("errorMessage", "Hệ thống đang gặp lỗi. Vui lòng thử lại sau.");
            return "user/register";
        }
        
        try {
            // Nếu có user với số điện thoại trùng và là guest user (chưa có password)
            // Kiểm tra password_hash chưa được tạo (bằng GUEST_USER_PASSWORD_MARKER)
            if (existingUserByPhone.isPresent()) {
                User existingGuestUser = existingUserByPhone.get();
                if (UserServiceImpl.isGuestUser(existingGuestUser)) {
                    // Cập nhật guest user thành user thật dựa trên thông tin mà người dùng cung cấp
                    existingGuestUser.setEmail(user.getEmail());
                    existingGuestUser.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
                    
                    // Cập nhật fullName: ưu tiên thông tin từ form đăng ký
                    if (user.getFullName() != null && !user.getFullName().trim().isEmpty()) {
                        existingGuestUser.setFullName(user.getFullName());
                    }
                    
                    // Cập nhật phoneNumber nếu có (mặc dù đã trùng nhưng có thể cập nhật format)
                    if (user.getPhoneNumber() != null && !user.getPhoneNumber().trim().isEmpty()) {
                        existingGuestUser.setPhoneNumber(user.getPhoneNumber());
                    }
                    
                    // Cập nhật address: ưu tiên thông tin từ form đăng ký
                    if (user.getAddress() != null && !user.getAddress().trim().isEmpty()) {
                        existingGuestUser.setAddress(user.getAddress());
                    }
                    
                    existingGuestUser.setRole(customerRole.get());
                    existingGuestUser.setStatus(UserStatus.ACTIVE);
                    
                    userRepository.save(existingGuestUser);
                    redirectAttributes.addFlashAttribute("successMessage", "Đăng ký thành công! Tài khoản đã được cập nhật từ thông tin khách hàng. Vui lòng đăng nhập.");
                    return "redirect:/login";
                } else {
                    // User đã có password, không cho đăng ký với số điện thoại này
                    model.addAttribute("errorMessage", "Số điện thoại này đã được sử dụng. Vui lòng sử dụng số điện thoại khác hoặc đăng nhập.");
                    return "user/register";
                }
            }
            
            // Nếu có user với email trùng nhưng là guest user (password_hash chưa được tạo), cập nhật
            if (existingUserByEmail.isPresent()) {
                User existingGuestUser = existingUserByEmail.get();
                if (UserServiceImpl.isGuestUser(existingGuestUser)) {
                    // Cập nhật guest user thành user thật dựa trên thông tin mà người dùng cung cấp
                    existingGuestUser.setEmail(user.getEmail());
                    existingGuestUser.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
                    
                    // Cập nhật fullName: ưu tiên thông tin từ form đăng ký
                    if (user.getFullName() != null && !user.getFullName().trim().isEmpty()) {
                        existingGuestUser.setFullName(user.getFullName());
                    }
                    
                    // Cập nhật phoneNumber nếu có
                    if (user.getPhoneNumber() != null && !user.getPhoneNumber().trim().isEmpty()) {
                        existingGuestUser.setPhoneNumber(user.getPhoneNumber());
                    }
                    
                    // Cập nhật address: ưu tiên thông tin từ form đăng ký
                    if (user.getAddress() != null && !user.getAddress().trim().isEmpty()) {
                        existingGuestUser.setAddress(user.getAddress());
                    }
                    
                    existingGuestUser.setRole(customerRole.get());
                    existingGuestUser.setStatus(UserStatus.ACTIVE);
                    
                    userRepository.save(existingGuestUser);
                    redirectAttributes.addFlashAttribute("successMessage", "Đăng ký thành công! Tài khoản đã được cập nhật từ thông tin khách hàng. Vui lòng đăng nhập.");
                    return "redirect:/login";
                }
            }
            
            // Tạo user mới
            user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
            user.setRole(customerRole.get());
            user.setStatus(UserStatus.ACTIVE);
            userRepository.save(user);
            redirectAttributes.addFlashAttribute("successMessage", "Đăng ký thành công! Vui lòng đăng nhập.");
            return "redirect:/login";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Có lỗi xảy ra khi đăng ký: " + e.getMessage());
            return "user/register";
        }
    }
}
