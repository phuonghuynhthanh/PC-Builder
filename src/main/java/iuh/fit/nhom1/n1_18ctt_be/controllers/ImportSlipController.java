package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.ProductDTO;
import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlip;
import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlipDetail;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.Supplier;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipDetailRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.SupplierRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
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

@Slf4j
@Controller
@RequestMapping("/admin/importslips")
@RequiredArgsConstructor
public class ImportSlipController {

    private final ImportSlipRepository importSlipRepository;
    private final ImportSlipDetailRepository importSlipDetailRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * READ: Hiển thị danh sách tất cả import slips với filter và phân trang
     */
    @GetMapping
    public String listImportSlips(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "supplierSearch", required = false) String supplierSearch,
            @RequestParam(value = "adminId", required = false) Long adminId,
            @RequestParam(value = "minAmount", required = false) BigDecimal minAmount,
            @RequestParam(value = "maxAmount", required = false) BigDecimal maxAmount,
            @RequestParam(value = "status", required = false) SlipStatus status,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Convert LocalDate to LocalDateTime for query
        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        
        // Normalize supplier search (trim and set to null if empty)
        String normalizedSupplierSearch = (supplierSearch != null && !supplierSearch.trim().isEmpty()) 
                ? supplierSearch.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("importSlipId").descending());
        
        // Get filtered results with pagination
        Page<ImportSlip> importSlipPage = importSlipRepository.findWithFiltersPageable(
                startDateTime,
                endDateTime,
                normalizedSupplierSearch,
                adminId,
                minAmount,
                maxAmount,
                status,
                pageable
        );
        
        // Add data for filters
        model.addAttribute("importSlipPage", importSlipPage);
        model.addAttribute("slipStatuses", SlipStatus.values());
        model.addAttribute("suppliers", supplierRepository.findAll());
        model.addAttribute("admins", userRepository.findAll().stream()
                .filter(user -> user.getRole() != null && user.getRole().getRoleName() == RoleType.ADMIN)
                .toList());
        
        // Keep filter values for form
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("supplierSearch", supplierSearch);
        model.addAttribute("adminId", adminId);
        model.addAttribute("minAmount", minAmount);
        model.addAttribute("maxAmount", maxAmount);
        model.addAttribute("status", status);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = importSlipPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/importslips/list";
    }

    /**
     * CREATE: Hiển thị form tạo mới phiếu nhập
     */
    @GetMapping("/new")
    public String showNewImportSlipForm(Model model, 
                                        @AuthenticationPrincipal User currentUser,
                                        RedirectAttributes redirectAttributes) {
        // Validate authentication
        if (currentUser == null) {
            log.warn("Unauthenticated user attempted to access create import slip form");
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng đăng nhập để tiếp tục!");
            return "redirect:/login";
        }
        
        // Validate admin role
        if (currentUser.getRole() == null || currentUser.getRole().getRoleName() != RoleType.ADMIN) {
            log.warn("Non-admin user attempted to access create import slip form: userId={}, role={}", 
                    currentUser.getUserId(), 
                    currentUser.getRole() != null ? currentUser.getRole().getRoleName() : "null");
            redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền truy cập trang này!");
            return "redirect:/access-denied";
        }
        
        // Lấy danh sách suppliers và products để hiển thị trong form
        model.addAttribute("suppliers", supplierRepository.findAll());
        
        // Convert Product entities to DTOs để tránh vòng lặp vô hạn khi serialize
        List<ProductDTO> productDTOs = productRepository.findAll().stream()
                .map(product -> ProductDTO.builder()
                        .productId(product.getProductId())
                        .productName(product.getProductName())
                        .sku(product.getSku())
                        .mainImageUrl(product.getMainImageUrl())
                        .stockQuantity(product.getStockQuantity())
                        .build())
                .collect(Collectors.toList());
        model.addAttribute("products", productDTOs);
        
        model.addAttribute("pageTitle", "Tạo mới Phiếu nhập");
        model.addAttribute("isEditMode", false);
        
        // Set default values - không cần set importSlip object vì không dùng trong form
        // Chỉ cần set default date
        model.addAttribute("defaultImportDate", LocalDateTime.now());
        
        return "admin/importslips/new";
    }

    /**
     * CREATE: Lưu phiếu nhập mới
     */
    @Transactional
    @PostMapping("/save")
    public String saveImportSlip(
            @RequestParam("supplierId") Long supplierId,
            @RequestParam("importDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime importDate,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            @RequestParam("importPrices") List<BigDecimal> importPrices,
            @AuthenticationPrincipal User currentUser,
            RedirectAttributes redirectAttributes) {
        
        try {
            // Validate authentication
            if (currentUser == null) {
                log.warn("Unauthenticated user attempted to save import slip");
                redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng đăng nhập để tiếp tục!");
                return "redirect:/login";
            }
            
            // Validate admin role
            if (currentUser.getRole() == null || currentUser.getRole().getRoleName() != RoleType.ADMIN) {
                log.warn("Non-admin user attempted to save import slip: userId={}, role={}", 
                        currentUser.getUserId(), 
                        currentUser.getRole() != null ? currentUser.getRole().getRoleName() : "null");
                redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền thực hiện thao tác này!");
                return "redirect:/access-denied";
            }
            
            // Validate input
            if (productIds == null || productIds.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng thêm ít nhất một sản phẩm!");
                return "redirect:/admin/importslips/new";
            }
            
            if (productIds.size() != quantities.size() || productIds.size() != importPrices.size()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Dữ liệu sản phẩm không hợp lệ!");
                return "redirect:/admin/importslips/new";
            }
            
            // Lấy supplier
            Optional<Supplier> supplierOpt = supplierRepository.findById(supplierId);
            if (supplierOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy nhà cung cấp!");
                return "redirect:/admin/importslips/new";
            }
            
            // Tính tổng tiền
            BigDecimal totalPrice = BigDecimal.ZERO;
            for (int i = 0; i < productIds.size(); i++) {
                BigDecimal price = importPrices.get(i);
                int quantity = quantities.get(i);
                totalPrice = totalPrice.add(price.multiply(BigDecimal.valueOf(quantity)));
            }
            
            // Tạo ImportSlip
            ImportSlip importSlip = ImportSlip.builder()
                    .admin(currentUser)
                    .supplier(supplierOpt.get())
                    .importDate(importDate != null ? importDate : LocalDateTime.now())
                    .status(SlipStatus.CREATED)
                    .totalPrice(totalPrice)
                    .build();
            
            ImportSlip savedSlip = importSlipRepository.save(importSlip);
            
            // Tạo ImportSlipDetails
            for (int i = 0; i < productIds.size(); i++) {
                Long productId = productIds.get(i);
                Integer quantity = quantities.get(i);
                BigDecimal importPrice = importPrices.get(i);
                
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    ImportSlipDetail detail = ImportSlipDetail.builder()
                            .importSlip(savedSlip)
                            .product(productOpt.get())
                            .quantity(quantity)
                            .importPrice(importPrice)
                            .build();
                    importSlipDetailRepository.save(detail);
                } else {
                    log.warn("Không tìm thấy sản phẩm với ID: {}", productId);
                }
            }
            
            log.info("Tạo phiếu nhập mới thành công với ID: {}", savedSlip.getImportSlipId());
            redirectAttributes.addFlashAttribute("successMessage", "Tạo phiếu nhập mới thành công!");
            return "redirect:/admin/importslips/" + savedSlip.getImportSlipId();
            
        } catch (Exception e) {
            log.error("Lỗi khi tạo phiếu nhập mới", e);
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi tạo phiếu nhập: " + e.getMessage());
            return "redirect:/admin/importslips/new";
        }
    }

    /**
     * READ: Hiển thị chi tiết import slip
     */
    @GetMapping("/{id}")
    public String viewImportSlipDetail(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<ImportSlip> importSlipOpt = importSlipRepository.findByIdWithRelations(id);
        
        if (importSlipOpt.isPresent()) {
            ImportSlip importSlip = importSlipOpt.get();
            model.addAttribute("importSlip", importSlip);
            model.addAttribute("pageTitle", "Chi tiết Phiếu nhập #" + importSlip.getImportSlipId());
            model.addAttribute("isEditMode", false);
            model.addAttribute("slipStatuses", SlipStatus.values());
            return "admin/importslips/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu nhập với ID: " + id);
            return "redirect:/admin/importslips";
        }
    }

    /**
     * UPDATE: Cập nhật trạng thái phiếu nhập
     * Logic:
     * - CREATED → CONFIRMED_FULL: Không thay đổi tồn kho
     * - CONFIRMED_FULL → COMPLETED: Cộng tồn kho (chỉ luồng này)
     * - CREATED → CONFIRMED_PARTIAL: Không thay đổi tồn kho
     * - CONFIRMED_PARTIAL → CANCELLED: Không thay đổi tồn kho
     * - CREATED → CANCELLED: Không thay đổi tồn kho
     * - CONFIRMED_FULL: Chỉ có thể chuyển sang COMPLETED
     * - CONFIRMED_PARTIAL: Chỉ có thể chuyển sang CANCELLED
     * - COMPLETED và CANCELLED: Trạng thái cuối cùng, không thể thay đổi
     */
    @Transactional
    @PostMapping("/update-status/{id}")
    public String updateImportSlipStatus(@PathVariable("id") Long id,
                                         @RequestParam("status") SlipStatus newStatus,
                                         RedirectAttributes redirectAttributes) {
        // Load import slip với relations để có thể truy cập importSlipDetails
        Optional<ImportSlip> importSlipOpt = importSlipRepository.findByIdWithRelations(id);
        
        if (importSlipOpt.isPresent()) {
            ImportSlip importSlip = importSlipOpt.get();
            SlipStatus oldStatus = importSlip.getStatus();
            
            log.info("Cập nhật trạng thái phiếu nhập ID: {} từ {} sang {}", id, oldStatus, newStatus);
            
            try {
                // Validation: Không cho phép chuyển từ COMPLETED hoặc CANCELLED sang trạng thái khác
                if (oldStatus == SlipStatus.COMPLETED || oldStatus == SlipStatus.CANCELLED) {
                    log.warn("Không thể thay đổi trạng thái từ {} (trạng thái cuối cùng)", oldStatus);
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "Không thể thay đổi trạng thái phiếu nhập đã hoàn thành hoặc đã hủy!");
                    return "redirect:/admin/importslips/" + id;
                }
                
                // Validation: CONFIRMED_FULL chỉ có thể chuyển sang COMPLETED
                if (oldStatus == SlipStatus.CONFIRMED_FULL && newStatus != SlipStatus.COMPLETED) {
                    log.warn("Sau CONFIRMED_FULL chỉ có thể chuyển sang COMPLETED, không thể chuyển sang {}", newStatus);
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "Sau khi xác nhận đủ (CONFIRMED_FULL), chỉ có thể chuyển sang hoàn thành (COMPLETED)!");
                    return "redirect:/admin/importslips/" + id;
                }
                
                // Validation: CONFIRMED_PARTIAL chỉ có thể chuyển sang CANCELLED
                if (oldStatus == SlipStatus.CONFIRMED_PARTIAL && newStatus != SlipStatus.CANCELLED) {
                    log.warn("Sau CONFIRMED_PARTIAL chỉ có thể chuyển sang CANCELLED, không thể chuyển sang {}", newStatus);
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "Sau khi xác nhận thiếu (CONFIRMED_PARTIAL), chỉ có thể chuyển sang hủy (CANCELLED)!");
                    return "redirect:/admin/importslips/" + id;
                }
                
                // Xử lý logic tăng số lượng sản phẩm
                if (oldStatus != newStatus) {
                    List<ImportSlipDetail> details = importSlip.getImportSlipDetails();
                    
                    // Kiểm tra xem có chi tiết phiếu nhập không
                    if (details == null || details.isEmpty()) {
                        log.warn("Phiếu nhập ID: {} không có chi tiết sản phẩm", id);
                        redirectAttributes.addFlashAttribute("errorMessage", "Phiếu nhập không có chi tiết sản phẩm!");
                        return "redirect:/admin/importslips/" + id;
                    }
                    
                    log.info("Phiếu nhập có {} chi tiết sản phẩm", details.size());
                    
                    // Chỉ cộng tồn kho khi chuyển từ CONFIRMED_FULL sang COMPLETED
                    if (oldStatus == SlipStatus.CONFIRMED_FULL && newStatus == SlipStatus.COMPLETED) {
                        log.info("Chuyển từ CONFIRMED_FULL sang COMPLETED - Cộng số lượng sản phẩm vào tồn kho");
                        for (ImportSlipDetail detail : details) {
                            Product product = detail.getProduct();
                            if (product == null) {
                                log.error("Chi tiết phiếu nhập ID: {} không có sản phẩm", detail.getImportDetailId());
                                continue;
                            }
                            int oldStock = product.getStockQuantity();
                            int quantityToAdd = detail.getQuantity();
                            int newStock = oldStock + quantityToAdd;
                            
                            log.info("Sản phẩm {}: {} + {} = {}", 
                                product.getProductName(), oldStock, quantityToAdd, newStock);
                            
                            product.setStockQuantity(newStock);
                            productRepository.save(product);
                        }
                    } else {
                        log.info("Chuyển từ {} sang {} - Không thay đổi tồn kho", oldStatus, newStatus);
                    }
                } else {
                    log.info("Trạng thái không thay đổi, bỏ qua cập nhật stock");
                }
                
                // Cập nhật trạng thái
                importSlip.setStatus(newStatus);
                importSlipRepository.save(importSlip);
                log.info("Cập nhật trạng thái phiếu nhập thành công");
                redirectAttributes.addFlashAttribute("successMessage", "Cập nhật trạng thái phiếu nhập thành công!");
            } catch (Exception e) {
                log.error("Lỗi khi cập nhật trạng thái phiếu nhập ID: {}", id, e);
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            log.warn("Không tìm thấy phiếu nhập với ID: {}", id);
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu nhập với ID: " + id);
        }
        
        return "redirect:/admin/importslips/" + id;
    }
}

