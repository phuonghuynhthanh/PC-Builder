package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.Supplier;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SupplierStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.SupplierRepository;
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
@RequestMapping("/admin/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierRepository supplierRepository;

    private final int DEFAULT_PAGE_SIZE = 10;

    /**
     * Xử lý yêu cầu GET để hiển thị danh sách tất cả nhà cung cấp có phân trang và filter.
     */
    @GetMapping
    public String listSuppliers(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SupplierStatus status,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Normalize search (trim and set to null if empty)
        String normalizedSearch = (search != null && !search.trim().isEmpty()) 
                ? search.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("supplierId").descending());
        
        // Kiểm tra nếu có bất kỳ filter nào được áp dụng
        boolean hasFilters = normalizedSearch != null || status != null;
        
        Page<Supplier> supplierPage;
        if (hasFilters) {
            // Sử dụng filter method
            supplierPage = supplierRepository.findWithFilters(
                    normalizedSearch,
                    status,
                    pageable
            );
        } else {
            // Không có filter, lấy tất cả
            supplierPage = supplierRepository.findAll(pageable);
        }
        
        // Add data for filters
        model.addAttribute("supplierPage", supplierPage);
        model.addAttribute("supplierStatuses", SupplierStatus.values());
        
        // Keep filter values for form
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("currentSize", size);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = supplierPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/suppliers/list";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form tạo mới nhà cung cấp.
     */
    @GetMapping("/new")
    public String showNewSupplierForm(Model model) {
        Supplier newSupplier = new Supplier();
        newSupplier.setStatus(SupplierStatus.ACTIVE);
        model.addAttribute("supplier", newSupplier);
        model.addAttribute("pageTitle", "Thêm mới Nhà cung cấp");
        model.addAttribute("supplierStatuses", SupplierStatus.values());
        return "admin/suppliers/form";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form chỉnh sửa nhà cung cấp hiện có.
     */
    @GetMapping("/edit/{id}")
    public String showEditSupplierForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Supplier> supplierOpt = supplierRepository.findById(id);
        if (supplierOpt.isPresent()) {
            model.addAttribute("supplier", supplierOpt.get());
            model.addAttribute("pageTitle", "Chỉnh sửa Nhà cung cấp");
            model.addAttribute("supplierStatuses", SupplierStatus.values());
            return "admin/suppliers/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy nhà cung cấp với ID: " + id);
            return "redirect:/admin/suppliers";
        }
    }

    /**
     * Xử lý yêu cầu POST để lưu nhà cung cấp mới hoặc cập nhật nhà cung cấp hiện có.
     */
    @PostMapping("/save")
    public String saveSupplier(@ModelAttribute("supplier") Supplier supplier, RedirectAttributes redirectAttributes) {
        try {
            supplierRepository.save(supplier);
            String message = (supplier.getSupplierId() == null) ? "Tạo mới nhà cung cấp thành công!" : "Cập nhật nhà cung cấp thành công!";
            redirectAttributes.addFlashAttribute("successMessage", message);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi khi lưu: " + e.getMessage());
        }
        return "redirect:/admin/suppliers";
    }

    /**
     * Xử lý yêu cầu GET để thực hiện xóa mềm (đặt trạng thái thành INACTIVE) cho nhà cung cấp.
     */
    @GetMapping("/delete/{id}")
    public String deleteSupplier(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Supplier> supplierOpt = supplierRepository.findById(id);
        if (supplierOpt.isPresent()) {
            Supplier supplier = supplierOpt.get();
            supplier.setStatus(SupplierStatus.INACTIVE);
            try {
                supplierRepository.save(supplier);
                redirectAttributes.addFlashAttribute("successMessage", "Đã ẩn nhà cung cấp thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy nhà cung cấp với ID: " + id);
        }
        return "redirect:/admin/suppliers";
    }
}