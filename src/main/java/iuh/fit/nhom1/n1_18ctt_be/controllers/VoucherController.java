package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherType;
import iuh.fit.nhom1.n1_18ctt_be.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/admin/vouchers")
@RequiredArgsConstructor
public class VoucherController {

    private final VoucherRepository voucherRepository;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * Xử lý yêu cầu GET để hiển thị danh sách tất cả voucher với filter và pagination.
     */
    @GetMapping
    public String listVouchers(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "discountType", required = false) VoucherType discountType,
            @RequestParam(value = "status", required = false) VoucherStatus status,
            @RequestParam(value = "maxMinimumOrderValue", required = false) BigDecimal maxMinimumOrderValue,
            @RequestParam(value = "maxUsageLimit", required = false) Integer maxUsageLimit,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Convert LocalDate to LocalDateTime for query
        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        
        // Normalize code search (trim and set to null if empty)
        String normalizedCode = (code != null && !code.trim().isEmpty()) 
                ? code.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("voucherId").descending());
        
        // Get filtered results with pagination
        Page<Voucher> vouchersPage = voucherRepository.findWithFilters(
                normalizedCode,
                discountType,
                status,
                maxMinimumOrderValue,
                maxUsageLimit,
                startDateTime,
                endDateTime,
                pageable
        );
        
        // Add data for filters
        model.addAttribute("vouchersPage", vouchersPage);
        model.addAttribute("voucherStatuses", VoucherStatus.values());
        model.addAttribute("voucherTypes", VoucherType.values());
        
        // Keep filter values for form
        model.addAttribute("code", code);
        model.addAttribute("discountType", discountType);
        model.addAttribute("status", status);
        model.addAttribute("maxMinimumOrderValue", maxMinimumOrderValue);
        model.addAttribute("maxUsageLimit", maxUsageLimit);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = vouchersPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/vouchers/list";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form tạo mới voucher.
     */
    @GetMapping("/new")
    public String showNewVoucherForm(Model model) {
        Voucher newVoucher = new Voucher();
        newVoucher.setStatus(VoucherStatus.ACTIVE);
        newVoucher.setDiscountType(VoucherType.FIXED_AMOUNT);
        newVoucher.setStartDate(LocalDateTime.now());
        newVoucher.setEndDate(LocalDateTime.now().plusMonths(1));
        newVoucher.setUsageLimit(100);

        model.addAttribute("voucher", newVoucher);
        model.addAttribute("pageTitle", "Thêm mới Mã giảm giá");
        model.addAttribute("voucherTypes", VoucherType.values());
        model.addAttribute("voucherStatuses", VoucherStatus.values());
        return "admin/vouchers/form";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form chỉnh sửa voucher hiện có.
     */
    @GetMapping("/edit/{id}")
    public String showEditVoucherForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Voucher> voucherOpt = voucherRepository.findById(id);
        if (voucherOpt.isPresent()) {
            model.addAttribute("voucher", voucherOpt.get());
            model.addAttribute("pageTitle", "Chỉnh sửa Mã giảm giá");
            model.addAttribute("voucherTypes", VoucherType.values());
            model.addAttribute("voucherStatuses", VoucherStatus.values());
            return "admin/vouchers/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy mã giảm giá với ID: " + id);
            return "redirect:/admin/vouchers";
        }
    }

    /**
     * Xử lý yêu cầu POST để lưu voucher mới hoặc cập nhật voucher hiện có.
     */
    @PostMapping("/save")
    public String saveVoucher(@ModelAttribute("voucher") Voucher voucher, BindingResult bindingResult, RedirectAttributes redirectAttributes, Model model) {

        Optional<Voucher> existingVoucher = voucherRepository.findByCode(voucher.getCode());
        if (existingVoucher.isPresent() && (voucher.getVoucherId() == null || !existingVoucher.get().getVoucherId().equals(voucher.getVoucherId()))) {
             model.addAttribute("errorMessage", "Mã voucher '" + voucher.getCode() + "' đã tồn tại.");
             model.addAttribute("voucher", voucher);
             model.addAttribute("pageTitle", (voucher.getVoucherId() == null) ? "Thêm mới Mã giảm giá" : "Chỉnh sửa Mã giảm giá");
             model.addAttribute("voucherTypes", VoucherType.values());
             model.addAttribute("voucherStatuses", VoucherStatus.values());
             return "admin/vouchers/form";
        }

        try {
             if (voucher.getStatus() == VoucherStatus.ACTIVE || voucher.getStatus() == null) {
                 if (voucher.getEndDate() != null && voucher.getEndDate().isBefore(LocalDateTime.now())) {
                     voucher.setStatus(VoucherStatus.EXPIRED);
                 } else {
                     voucher.setStatus(VoucherStatus.ACTIVE);
                 }
             }

            voucherRepository.save(voucher);
            String message = (voucher.getVoucherId() == null) ? "Tạo mới mã giảm giá thành công!" : "Cập nhật mã giảm giá thành công!";
            redirectAttributes.addFlashAttribute("successMessage", message);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi khi lưu: " + e.getMessage());
        }
        return "redirect:/admin/vouchers";
    }

    /**
     * Xử lý yêu cầu GET để thực hiện xóa mềm (đặt trạng thái thành INACTIVE) cho voucher.
     */
    @GetMapping("/delete/{id}")
    public String deleteVoucher(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Voucher> voucherOpt = voucherRepository.findById(id);
        if (voucherOpt.isPresent()) {
            Voucher voucher = voucherOpt.get();
            voucher.setStatus(VoucherStatus.INACTIVE);
            try {
                voucherRepository.save(voucher);
                redirectAttributes.addFlashAttribute("successMessage", "Đã vô hiệu hóa mã giảm giá thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy mã giảm giá với ID: " + id);
        }
        return "redirect:/admin/vouchers";
    }

    /**
     * Kích hoạt lại voucher đang ở trạng thái INACTIVE nếu vẫn còn hạn sử dụng.
     */
    @GetMapping("/activate/{id}")
    public String activateVoucher(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Voucher> voucherOpt = voucherRepository.findById(id);
        if (voucherOpt.isPresent()) {
            Voucher voucher = voucherOpt.get();
            if (voucher.getEndDate() != null && voucher.getEndDate().isBefore(LocalDateTime.now())) {
                voucher.setStatus(VoucherStatus.EXPIRED);
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể kích hoạt: voucher đã hết hạn.");
            } else {
                voucher.setStatus(VoucherStatus.ACTIVE);
                try {
                    voucherRepository.save(voucher);
                    redirectAttributes.addFlashAttribute("successMessage", "Đã kích hoạt mã giảm giá thành công!");
                } catch (Exception e) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
                }
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy mã giảm giá với ID: " + id);
        }
        return "redirect:/admin/vouchers";
    }
}