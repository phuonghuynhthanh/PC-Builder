package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.*;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.*;
import iuh.fit.nhom1.n1_18ctt_be.services.CloudinaryService;
import jakarta.persistence.EntityManager; // Thêm import EntityManager
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional; // Thêm import Transactional
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/admin/hotpcconfigs")
@RequiredArgsConstructor
public class HotPCConfigController {

    private final HotPCConfigRepository hotPCConfigRepository;
    private final HotPCConfigDetailRepository hotPCConfigDetailRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductPriceRepository productPriceRepository;
    private final EntityManager entityManager; // Thêm EntityManager
    private final CloudinaryService cloudinaryService;

    private final int DEFAULT_PAGE_SIZE = 10;

    /**
     * Xử lý yêu cầu GET để hiển thị danh sách các cấu hình PC hot.
     */
    @GetMapping
    public String listHotPCConfigs(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "minPrice", required = false) String minPriceStr,
            @RequestParam(value = "maxPrice", required = false) String maxPriceStr,
            @RequestParam(value = "status", required = false) String statusStr,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Xử lý filter parameters
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        ConfigStatus status = null;
        
        try {
            if (minPriceStr != null && !minPriceStr.trim().isEmpty()) {
                minPrice = new BigDecimal(minPriceStr.replace(",", ""));
            }
        } catch (NumberFormatException e) {
            // Ignore invalid price
        }
        
        try {
            if (maxPriceStr != null && !maxPriceStr.trim().isEmpty()) {
                maxPrice = new BigDecimal(maxPriceStr.replace(",", ""));
            }
        } catch (NumberFormatException e) {
            // Ignore invalid price
        }
        
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            try {
                status = ConfigStatus.fromCode(statusStr);
            } catch (IllegalArgumentException e) {
                // Ignore invalid status
            }
        }
        
        String searchName = (name != null && !name.trim().isEmpty()) ? name.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("configId").ascending());
        
        // Lấy danh sách với filter và phân trang
        Page<HotPCConfig> hotConfigPage = hotPCConfigRepository.findWithFilters(
                searchName, minPrice, maxPrice, status, pageable);
        
        model.addAttribute("hotConfigPage", hotConfigPage);
        model.addAttribute("configStatuses", ConfigStatus.values());
        
        // Giữ lại giá trị filter để hiển thị lại trong form
        model.addAttribute("filterName", name);
        model.addAttribute("filterMinPrice", minPriceStr);
        model.addAttribute("filterMaxPrice", maxPriceStr);
        model.addAttribute("filterStatus", statusStr);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = hotConfigPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "admin/hotpcconfigs/list";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form tạo mới cấu hình PC hot (chỉ tên và mô tả).
     */
    @GetMapping("/new")
    public String showNewHotPCConfigForm(Model model) {
        HotPCConfig newConfig = new HotPCConfig();
        newConfig.setStatus(ConfigStatus.ACTIVE);
        newConfig.setTotalPrice(BigDecimal.ZERO);

        model.addAttribute("hotConfig", newConfig);
        model.addAttribute("pageTitle", "Thêm mới cấu hình đề xuất");
        model.addAttribute("isEditMode", false);
        model.addAttribute("configStatuses", ConfigStatus.values());
        return "admin/hotpcconfigs/form";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form chỉnh sửa cấu hình PC hot (chỉ tên và mô tả).
     */
    @GetMapping("/edit/{id}")
    public String showEditHotPCConfigForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(id);
        if (configOpt.isPresent()) {
            model.addAttribute("hotConfig", configOpt.get());
            model.addAttribute("pageTitle", "Chỉnh sửa cấu hình đề xuất");
            model.addAttribute("isEditMode", true);
            model.addAttribute("configStatuses", ConfigStatus.values());
            return "admin/hotpcconfigs/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy cấu hình với ID: " + id);
            return "redirect:/admin/hotpcconfigs";
        }
    }

    /**
     * Xử lý yêu cầu POST để lưu cấu hình PC hot mới hoặc cập nhật cấu hình hiện có (chỉ tên và mô tả).
     */
    @PostMapping("/save")
    public String saveHotPCConfig(@ModelAttribute("hotConfig") HotPCConfig hotConfig,
                                   @RequestParam(value = "previewImageFile", required = false) MultipartFile previewImageFile,
                                   RedirectAttributes redirectAttributes, Model model) {

        // Kiểm tra trùng tên
        Optional<HotPCConfig> existingConfig = hotPCConfigRepository.findByConfigName(hotConfig.getConfigName());
        if (existingConfig.isPresent() && (hotConfig.getConfigId() == null || !existingConfig.get().getConfigId().equals(hotConfig.getConfigId()))) {
            model.addAttribute("errorMessage", "Tên cấu hình '" + hotConfig.getConfigName() + "' đã tồn tại.");
            model.addAttribute("hotConfig", hotConfig);
            model.addAttribute("pageTitle", (hotConfig.getConfigId() == null) ? "Thêm mới cấu hình đề xuất" : "Chỉnh sửa cấu hình đề xuất");
            model.addAttribute("isEditMode", hotConfig.getConfigId() != null);
            model.addAttribute("configStatuses", ConfigStatus.values());
            return "admin/hotpcconfigs/form";
        }

        try {
            // Xử lý upload ảnh preview
            if (previewImageFile != null && !previewImageFile.isEmpty()) {
                // Validate file type
                String contentType = previewImageFile.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    model.addAttribute("errorMessage", "File phải là hình ảnh (JPG, PNG, etc.).");
                    model.addAttribute("hotConfig", hotConfig);
                    model.addAttribute("pageTitle", (hotConfig.getConfigId() == null) ? "Thêm mới cấu hình đề xuất" : "Chỉnh sửa cấu hình đề xuất");
                    model.addAttribute("isEditMode", hotConfig.getConfigId() != null);
                    model.addAttribute("configStatuses", ConfigStatus.values());
                    return "admin/hotpcconfigs/form";
                }
                
                // Upload ảnh lên Cloudinary
                String imageUrl = cloudinaryService.uploadImage(previewImageFile);
                hotConfig.setUrl(imageUrl);
            } else {
                // Nếu không upload ảnh mới, giữ nguyên URL hiện tại (nếu đang edit)
                if (hotConfig.getConfigId() != null) {
                    hotPCConfigRepository.findById(hotConfig.getConfigId())
                            .ifPresent(currentConfig -> {
                                if (hotConfig.getUrl() == null || hotConfig.getUrl().isEmpty()) {
                                    hotConfig.setUrl(currentConfig.getUrl());
                                }
                            });
                }
            }
            
            // Nếu là tạo mới mà chưa có giá, đặt là 0
            if (hotConfig.getConfigId() == null && hotConfig.getTotalPrice() == null) {
                hotConfig.setTotalPrice(BigDecimal.ZERO);
            }
             // Giữ nguyên giá hiện tại khi chỉ sửa tên/mô tả
            else if (hotConfig.getConfigId() != null && hotConfig.getTotalPrice() == null) {
                 hotPCConfigRepository.findById(hotConfig.getConfigId()).ifPresent(currentConfig -> hotConfig.setTotalPrice(currentConfig.getTotalPrice()));
            }

            HotPCConfig savedConfig = hotPCConfigRepository.save(hotConfig);
            String message = (hotConfig.getConfigId() == null) ? "Tạo mới cấu hình thành công!" : "Cập nhật cấu hình thành công!";
            redirectAttributes.addFlashAttribute("successMessage", message);
            // Sau khi lưu, chuyển đến trang quản lý linh kiện nếu là tạo mới
            return "redirect:/admin/hotpcconfigs/components/" + savedConfig.getConfigId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi khi lưu: " + e.getMessage());
            e.printStackTrace();
            return "redirect:/admin/hotpcconfigs";
        }
    }

    /**
     * Xử lý yêu cầu GET để thực hiện xóa mềm (đặt trạng thái thành INACTIVE) cho cấu hình.
     */
    @GetMapping("/delete/{id}")
    public String deleteHotPCConfig(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(id);
        if (configOpt.isPresent()) {
            HotPCConfig config = configOpt.get();
            config.setStatus(ConfigStatus.INACTIVE);
            try {
                hotPCConfigRepository.save(config);
                redirectAttributes.addFlashAttribute("successMessage", "Đã ẩn cấu hình thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy cấu hình với ID: " + id);
        }
        return "redirect:/admin/hotpcconfigs";
    }

    /**
     * Khôi phục cấu hình (đặt trạng thái thành ACTIVE).
     */
    @GetMapping("/activate/{id}")
    public String activateHotPCConfig(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(id);
        if (configOpt.isPresent()) {
            HotPCConfig config = configOpt.get();
            config.setStatus(ConfigStatus.ACTIVE);
            try {
                hotPCConfigRepository.save(config);
                redirectAttributes.addFlashAttribute("successMessage", "Đã hiển thị cấu hình thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy cấu hình với ID: " + id);
        }
        return "redirect:/admin/hotpcconfigs";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị trang quản lý linh kiện cho một cấu hình.
     */
    @GetMapping("/components/{id}")
    public String showComponentsForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(id);
        if (configOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy cấu hình với ID: " + id);
            return "redirect:/admin/hotpcconfigs";
        }
        HotPCConfig config = configOpt.get();
        model.addAttribute("hotConfig", config);
        model.addAttribute("pageTitle", "Quản lý Linh kiện cho: " + config.getConfigName());

        // Lấy danh sách sản phẩm theo từng Category
        Map<String, List<Product>> productsByCategory = new HashMap<>();
        productsByCategory.put("CPU", findActiveProductsByCategoryName("Bộ vi xử lý (CPU)"));
        productsByCategory.put("Mainboard", findActiveProductsByCategoryName("Bo mạch chủ (Mainboard)"));
        productsByCategory.put("RAM", findActiveProductsByCategoryName("Bộ nhớ RAM (RAM)"));
        productsByCategory.put("Storage", findActiveProductsByCategoryName("Ổ cứng (Storage)"));
        productsByCategory.put("GPU", findActiveProductsByCategoryName("Card đồ họa (GPU)"));
        model.addAttribute("productsByCategory", productsByCategory);

        // Lấy danh sách linh kiện hiện tại của cấu hình này
        Map<String, Long> currentComponents = config.getConfigDetails().stream()
                .collect(Collectors.toMap(
                        detail -> detail.getProduct().getCategory().getCategoryName(),
                        detail -> detail.getProduct().getProductId()
                ));
        model.addAttribute("currentComponents", currentComponents);


        return "admin/hotpcconfigs/components";
    }

     /**
     * Xử lý yêu cầu POST để lưu các linh kiện đã chọn cho cấu hình.
     */
    @PostMapping("/components/save/{id}")
    @Transactional // Đảm bảo các thay đổi DB diễn ra nhất quán
    public String saveComponents(@PathVariable("id") Long id,
                                 @RequestParam Map<String, String> selectedProducts,
                                 RedirectAttributes redirectAttributes) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(id);
        if (configOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy cấu hình.");
            return "redirect:/admin/hotpcconfigs";
        }
        HotPCConfig config = configOpt.get();

        // Xóa các linh kiện cũ
        hotPCConfigDetailRepository.deleteAll(config.getConfigDetails());
        entityManager.flush();
        entityManager.clear();
        config = hotPCConfigRepository.findById(id).orElse(config);


        BigDecimal newTotalPrice = BigDecimal.ZERO;
        List<HotPCConfigDetail> newDetails = new ArrayList<>();

        for (Map.Entry<String, String> entry : selectedProducts.entrySet()) {
            try {
                Long productId = Long.parseLong(entry.getValue());
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isPresent()) {
                    Product product = productOpt.get();
                    HotPCConfigDetail detail = HotPCConfigDetail.builder()
                            .hotPCConfig(config)
                            .product(product)
                            .build();
                    newDetails.add(detail);

                    // Cộng giá sản phẩm vào tổng
                    BigDecimal price = productPriceRepository.findFirstByProductAndEndDateIsNullOrderByStartDateDesc(product)
                                            .map(ProductPrice::getPrice)
                                            .orElse(BigDecimal.ZERO);
                    newTotalPrice = newTotalPrice.add(price);
                }
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        }

        try {
             // Lưu các chi tiết mới
             hotPCConfigDetailRepository.saveAll(newDetails);

             // Cập nhật tổng giá và lưu lại config
             config.setTotalPrice(newTotalPrice);
             hotPCConfigRepository.save(config);

            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật linh kiện và tổng giá thành công!");
        } catch (Exception e) {
             redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi lưu linh kiện: " + e.getMessage());
             e.printStackTrace();
        }

        return "redirect:/admin/hotpcconfigs/components/" + id;
    }


    // --- HÀM TIỆN ÍCH ---

    /**
     * Tìm danh sách sản phẩm đang ACTIVE theo tên Category.
     */
    private List<Product> findActiveProductsByCategoryName(String categoryName) {
        Optional<Category> categoryOpt = categoryRepository.findByCategoryName(categoryName);
        if (categoryOpt.isPresent()) {
            return productRepository.findByCategoryAndStatus(categoryOpt.get(), ProductStatus.ACTIVE);
        }
        return List.of(); // Trả về list rỗng nếu không tìm thấy category
    }

}