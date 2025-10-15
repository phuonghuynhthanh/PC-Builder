package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.RoleRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    private final int DEFAULT_PAGE_SIZE = 10;

    /**
     * Xử lý yêu cầu GET để hiển thị danh sách tất cả người dùng với filter và pagination.
     */
    @GetMapping
    public String listUsers(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "roleId", required = false) Long roleId,
            @RequestParam(value = "status", required = false) String statusStr,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        UserStatus status = null;
        
        // Xử lý status parameter
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            try {
                status = UserStatus.fromCode(statusStr.trim());
            } catch (IllegalArgumentException e) {
                // Ignore invalid status
            }
        }
        
        // Xử lý search parameter
        String searchTrimmed = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("userId").descending());
        
        // Kiểm tra nếu có bất kỳ filter nào được áp dụng
        boolean hasFilters = searchTrimmed != null || roleId != null || status != null;
        
        Page<User> userPage;
        if (hasFilters) {
            // Sử dụng filter method với pagination
            userPage = userRepository.findWithFilters(searchTrimmed, roleId, status, pageable);
        } else {
            // Không có filter, lấy tất cả với pagination
            userPage = userRepository.findAll(pageable);
        }
        
        // Thêm các attributes cho view
        model.addAttribute("userPage", userPage);
        model.addAttribute("userStatuses", UserStatus.values());
        model.addAttribute("allRoles", roleRepository.findAll());
        
        // Giữ lại giá trị filter để hiển thị lại trong form
        model.addAttribute("searchKeyword", searchTrimmed);
        model.addAttribute("selectedRoleId", roleId);
        model.addAttribute("selectedStatus", statusStr);
        model.addAttribute("currentSize", size);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = userPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/users/list";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form tạo mới người dùng.
     */
    @GetMapping("/new")
    public String showNewUserForm(Model model) {
        User newUser = new User();
        newUser.setStatus(UserStatus.ACTIVE); // Mặc định active

        model.addAttribute("user", newUser);
        model.addAttribute("allRoles", roleRepository.findAll());
        model.addAttribute("pageTitle", "Thêm mới Người dùng");
        model.addAttribute("isEditMode", false);
        model.addAttribute("userStatuses", UserStatus.values());
        return "admin/users/form";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form chỉnh sửa người dùng hiện có.
     */
    @GetMapping("/edit/{id}")
    public String showEditUserForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            model.addAttribute("user", userOpt.get());
            model.addAttribute("allRoles", roleRepository.findAll());
            model.addAttribute("pageTitle", "Chỉnh sửa Người dùng");
            model.addAttribute("isEditMode", true);
            model.addAttribute("userStatuses", UserStatus.values());
            return "admin/users/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy người dùng với ID: " + id);
            return "redirect:/admin/users";
        }
    }

    /**
     * Xử lý yêu cầu POST để lưu người dùng mới hoặc cập nhật người dùng hiện có.
     */
    @PostMapping("/save")
    public String saveUser(@ModelAttribute("user") User user,
                           @RequestParam("rawPassword") String rawPassword,
                           BindingResult bindingResult,
                           RedirectAttributes redirectAttributes, Model model) {

        // Kiểm tra trùng email (chỉ khi tạo mới hoặc đổi email)
        Optional<User> existingUser = userRepository.findByEmail(user.getEmail());
        if (existingUser.isPresent() && (user.getUserId() == null || !existingUser.get().getUserId().equals(user.getUserId()))) {
            model.addAttribute("errorMessage", "Email '" + user.getEmail() + "' đã được sử dụng.");
            model.addAttribute("user", user);
            model.addAttribute("allRoles", roleRepository.findAll());
            model.addAttribute("pageTitle", (user.getUserId() == null) ? "Thêm mới Người dùng" : "Chỉnh sửa Người dùng");
            model.addAttribute("isEditMode", user.getUserId() != null);
            model.addAttribute("userStatuses", UserStatus.values());
            return "admin/users/form";
        }

        try {
            // Xử lý mật khẩu: Chỉ mã hóa và cập nhật nếu người dùng nhập mật khẩu mới
            if (rawPassword != null && !rawPassword.isEmpty()) {
                user.setPasswordHash(passwordEncoder.encode(rawPassword));
            } else if (user.getUserId() != null) {
                 // Nếu là edit và không nhập pass mới -> giữ nguyên pass cũ
                 userRepository.findById(user.getUserId()).ifPresent(currentUser -> user.setPasswordHash(currentUser.getPasswordHash()));
            } else {
                 // Nếu là tạo mới và không nhập pass -> lỗi
                 model.addAttribute("errorMessage", "Mật khẩu là bắt buộc khi tạo mới.");
                 return "admin/users/form";
            }

            userRepository.save(user);
            String message = (user.getUserId() == null) ? "Tạo mới người dùng thành công!" : "Cập nhật người dùng thành công!";
            redirectAttributes.addFlashAttribute("successMessage", message);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi khi lưu: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    /**
     * Xử lý yêu cầu GET để thực hiện xóa mềm (đặt trạng thái thành INACTIVE) cho người dùng.
     */
    @GetMapping("/delete/{id}")
    public String deleteUser(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setStatus(UserStatus.INACTIVE);
            try {
                userRepository.save(user);
                redirectAttributes.addFlashAttribute("successMessage", "Đã vô hiệu hóa người dùng thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy người dùng với ID: " + id);
        }
        return "redirect:/admin/users";
    }

    /**
     * Kích hoạt lại tài khoản người dùng (đặt trạng thái thành ACTIVE).
     */
    @GetMapping("/activate/{id}")
    public String activateUser(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setStatus(UserStatus.ACTIVE);
            try {
                userRepository.save(user);
                redirectAttributes.addFlashAttribute("successMessage", "Đã mở khóa người dùng thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy người dùng với ID: " + id);
        }
        return "redirect:/admin/users";
    }
}