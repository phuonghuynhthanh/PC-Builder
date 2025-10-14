package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.Category;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.CategoryStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryRepository categoryRepository;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * READ: Hiển thị danh sách tất cả categories với filter và pagination
     */
    @GetMapping
    public String listCategories(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(value = "status", required = false) String statusParam,
            @RequestParam(value = "search", required = false) String searchKeyword,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        CategoryStatus status = null;
        String searchKeywordTrimmed = null;
        
        // Xử lý filter
        try {
            if (statusParam != null && !statusParam.isEmpty()) {
                status = CategoryStatus.fromCode(statusParam);
            }
            
            if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
                searchKeywordTrimmed = searchKeyword.trim();
            }
        } catch (IllegalArgumentException e) {
            // Nếu status code không hợp lệ, reset status param
            statusParam = null;
        }
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("categoryId").ascending());
        
        // Kiểm tra nếu có bất kỳ filter nào được áp dụng
        boolean hasFilters = status != null || (searchKeywordTrimmed != null && !searchKeywordTrimmed.isEmpty());
        
        Page<Category> categoryPage;
        if (hasFilters) {
            // Sử dụng filter method
            categoryPage = categoryRepository.findWithFilters(status, searchKeywordTrimmed, pageable);
        } else {
            // Không có filter, lấy tất cả
            categoryPage = categoryRepository.findAll(pageable);
        }
        
        model.addAttribute("categoryPage", categoryPage);
        model.addAttribute("categories", categoryPage.getContent());
        model.addAttribute("categoryStatuses", CategoryStatus.values());
        model.addAttribute("selectedStatus", statusParam);
        model.addAttribute("searchKeyword", searchKeywordTrimmed);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = categoryPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/categories/list";
    }

    /**
     * CREATE (Step 1): Hiển thị form trống để tạo mới
     */
    @GetMapping("/new")
    public String showNewCategoryForm(Model model) {
        Category newCategory = new Category();
        newCategory.setStatus(CategoryStatus.ACTIVE);

        model.addAttribute("category", newCategory);
        model.addAttribute("pageTitle", "Thêm mới Danh mục");
        model.addAttribute("categoryStatuses", CategoryStatus.values());

        return "admin/categories/form";
    }

    /**
     * UPDATE (Step 1): Hiển thị form với dữ liệu của category cần sửa
     */
    @GetMapping("/edit/{id}")
    public String showEditCategoryForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Category> categoryOpt = categoryRepository.findById(id);

        if (categoryOpt.isPresent()) {
            model.addAttribute("category", categoryOpt.get());
            model.addAttribute("pageTitle", "Chỉnh sửa Danh mục");
            model.addAttribute("categoryStatuses", CategoryStatus.values());
            return "admin/categories/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy danh mục với ID: " + id);
            return "redirect:/admin/categories";
        }
    }

    /**
     * CREATE & UPDATE (Step 2): Lưu dữ liệu (từ cả form "new" và "edit")
     */
    @PostMapping("/save")
    public String saveCategory(@ModelAttribute("category") Category category, RedirectAttributes redirectAttributes) {
        try {
            categoryRepository.save(category);

            String message = (category.getCategoryId() == null) ? "Tạo mới danh mục thành công!" : "Cập nhật danh mục thành công!";
            redirectAttributes.addFlashAttribute("successMessage", message);

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi khi lưu: " + e.getMessage());
        }

        return "redirect:/admin/categories";
    }

    /**
     * DELETE: Xóa một category theo ID
     */
    @GetMapping("/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Category> categoryOpt = categoryRepository.findById(id);

        if (categoryOpt.isPresent()) {
            Category category = categoryOpt.get();

            category.setStatus(CategoryStatus.INACTIVE);
            try {
                categoryRepository.save(category);
                redirectAttributes.addFlashAttribute("successMessage", "Đã ẩn danh mục thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }

        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy danh mục với ID: " + id);
        }

        return "redirect:/admin/categories";
    }

    /**
     * UPDATE STATUS: Kích hoạt lại một category đã bị ẩn
     */
    @GetMapping("/activate/{id}")
    public String activateCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Category> categoryOpt = categoryRepository.findById(id);

        if (categoryOpt.isPresent()) {
            Category category = categoryOpt.get();

            category.setStatus(CategoryStatus.ACTIVE);
            try {
                categoryRepository.save(category);
                redirectAttributes.addFlashAttribute("successMessage", "Đã hiển thị danh mục thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }

        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy danh mục với ID: " + id);
        }

        return "redirect:/admin/categories";
    }
}