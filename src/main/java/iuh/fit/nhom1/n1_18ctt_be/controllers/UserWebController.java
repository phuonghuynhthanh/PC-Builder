package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.PCBuilderProductDTO;
import iuh.fit.nhom1.n1_18ctt_be.models.*;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.CategoryStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.CategoryRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.HotPCConfigRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductImageRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductPriceRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import iuh.fit.nhom1.n1_18ctt_be.services.SessionCartService;
import iuh.fit.nhom1.n1_18ctt_be.utils.ImageUrlUtils;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Controller
@RequiredArgsConstructor
public class UserWebController {

    private final ProductService productService;
    private final HotPCConfigRepository hotPCConfigRepository;
    private final ProductRepository productRepository;
    private final ProductPriceRepository productPriceRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductImageRepository productImageRepository;
    private final CategoryRepository categoryRepository;
    private final SessionCartService sessionCartService;

    @GetMapping({"/", "/home"})
    public String home(@RequestParam(value = "logout", required = false) String logout,
                       Model model) {
        // Xử lý logout message
        if (logout != null) {
            model.addAttribute("logoutMessage", "Bạn đã đăng xuất thành công.");
        }
        // Lấy danh sách sản phẩm active
        List<Product> activeProducts = productService.findActiveProducts();
        
        // Nhóm sản phẩm theo category và chọn 1 sản phẩm từ mỗi category (tối đa 5)
        List<Product> selectedProducts = activeProducts.stream()
                .collect(Collectors.groupingBy(
                    product -> product.getCategory().getCategoryId(),
                    Collectors.toList()
                ))
                .values()
                .stream()
                .map(categoryProducts -> categoryProducts.get(0)) // Lấy sản phẩm đầu tiên từ mỗi category
                .limit(5) // Giới hạn tối đa 5 sản phẩm
                .collect(Collectors.toList());
        
        // Lấy giá hiện tại cho mỗi sản phẩm và tạo DTO
        List<Map<String, Object>> productsWithPrice = selectedProducts.stream()
                .map(product -> {
                    Map<String, Object> productData = new HashMap<>();
                    productData.put("product", product);
                    
                    // Lấy giá hiện tại
                    productService.getCurrentPrice(product).ifPresent(price -> {
                        productData.put("currentPrice", price.getPrice());
                    });
                    
                    // Lấy hình ảnh chính hoặc hình ảnh đầu tiên
                    String imageUrl = product.getMainImageUrl();
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        // Nếu không có mainImageUrl, thử lấy từ danh sách images
                        // Lưu ý: images có thể là lazy loaded, nên chỉ truy cập nếu đã được load
                        try {
                            if (product.getImages() != null && !product.getImages().isEmpty()) {
                                ProductImage firstImage = product.getImages().get(0);
                                if (firstImage != null && firstImage.getUrl() != null) {
                                    imageUrl = firstImage.getUrl();
                                }
                            }
                        } catch (Exception e) {
                            // Nếu lazy loading fails, sử dụng placeholder
                        }
                    }
                    // Xử lý image URL
                    String finalImageUrl = imageUrl != null && !imageUrl.isEmpty() ? imageUrl : "https://via.placeholder.com/300x300?text=No+Image";
                    productData.put("imageUrl", ImageUrlUtils.convertToDirectImageUrl(finalImageUrl));
                    System.out.println(finalImageUrl);
                    return productData;
                })
                .collect(Collectors.toList());
        
        // Lấy danh sách hot configs active
        List<HotPCConfig> hotConfigs = hotPCConfigRepository.findByStatus(ConfigStatus.ACTIVE);
        
        // Lấy danh sách sản phẩm theo từng Category cho PC Builder modal
        Map<String, List<Product>> productsByCategory = new HashMap<>();
        productsByCategory.put("CPU", findActiveProductsByCategoryName("Bộ vi xử lý (CPU)"));
        productsByCategory.put("Mainboard", findActiveProductsByCategoryName("Bo mạch chủ (Mainboard)"));
        productsByCategory.put("RAM", findActiveProductsByCategoryName("Bộ nhớ RAM (RAM)"));
        productsByCategory.put("Storage", findActiveProductsByCategoryName("Ổ cứng (Storage)"));
        productsByCategory.put("GPU", findActiveProductsByCategoryName("Card đồ họa (GPU)"));
        model.addAttribute("productsByCategory", productsByCategory);
        
        // Tạo map giá sản phẩm cho PC Builder modal
        Map<Long, BigDecimal> productPrices = new HashMap<>();
        // Tạo map thông tin chi tiết sản phẩm (socket, memoryType, storageInterface, m2Slots, sataPorts)
        Map<Long, Map<String, Object>> productDetails = new HashMap<>();
        productsByCategory.values().forEach(products -> {
            products.forEach(product -> {
                productService.getCurrentPrice(product).ifPresent(price -> {
                    productPrices.put(product.getProductId(), price.getPrice());
                });
                
                // Lưu thông tin chi tiết sản phẩm
                Map<String, Object> details = new HashMap<>();
                details.put("socket", product.getSocket());
                details.put("memoryType", product.getMemoryType());
                details.put("storageInterface", product.getStorageInterface());
                details.put("m2Slots", product.getM2Slots());
                details.put("sataPorts", product.getSataPorts());
                productDetails.put(product.getProductId(), details);
            });
        });
        model.addAttribute("productPrices", productPrices);
        model.addAttribute("productDetails", productDetails);
        
        model.addAttribute("products", productsWithPrice);
        model.addAttribute("hotConfigs", hotConfigs);
        model.addAttribute("pageTitle", "Trang chủ");
        
        return "user/home";
    }


    /**
     * Xử lý yêu cầu GET để hiển thị chi tiết sản phẩm.
     */
    @GetMapping("/product/{id}")
    public String viewProductDetail(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/home";
        }
        
        Product product = productOpt.get();
        
        // Kiểm tra sản phẩm có ACTIVE không
        if (product.getStatus() != ProductStatus.ACTIVE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm này hiện không khả dụng.");
            return "redirect:/home";
        }
        
        // Lấy giá hiện tại
        BigDecimal currentPrice = productService.getCurrentPrice(product)
                .map(ProductPrice::getPrice)
                .orElse(null);
        
        // Lấy danh sách hình ảnh
        List<ProductImage> images = productImageRepository.findByProduct(product);
        
        // Lấy hình ảnh chính
        String mainImageUrl = product.getMainImageUrl();
        if (mainImageUrl == null || mainImageUrl.isEmpty()) {
            if (!images.isEmpty()) {
                mainImageUrl = images.get(0).getUrl();
            } else {
                mainImageUrl = "https://via.placeholder.com/600x600?text=No+Image";
            }
        }
        
        // Xử lý image URL cho hình ảnh chính
        String convertedMainImageUrl = ImageUrlUtils.convertToDirectImageUrl(mainImageUrl);
        
        // Xử lý image URL cho danh sách hình ảnh
        List<ProductImage> convertedImages = images.stream()
                .map(img -> {
                    ProductImage converted = new ProductImage();
                    converted.setImageId(img.getImageId());
                    converted.setUrl(ImageUrlUtils.convertToDirectImageUrl(img.getUrl()));
                    converted.setProduct(img.getProduct());
                    converted.setCreatedAt(img.getCreatedAt());
                    converted.setUpdatedAt(img.getUpdatedAt());
                    return converted;
                })
                .collect(Collectors.toList());
        
        model.addAttribute("product", product);
        model.addAttribute("currentPrice", currentPrice);
        model.addAttribute("images", convertedImages);
        model.addAttribute("mainImageUrl", convertedMainImageUrl);
        model.addAttribute("pageTitle", product.getProductName());
        
        return "user/product-detail";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị chi tiết cấu hình PC.
     */
    @GetMapping("/config/{id}")
    public String viewConfigDetail(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(id);
        
        if (configOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy cấu hình với ID: " + id);
            return "redirect:/home";
        }
        
        HotPCConfig config = configOpt.get();
        
        // Kiểm tra cấu hình có ACTIVE không
        if (config.getStatus() != ConfigStatus.ACTIVE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cấu hình này hiện không khả dụng.");
            return "redirect:/home";
        }
        
        // Lấy danh sách linh kiện với thông tin chi tiết
        List<Map<String, Object>> components = new ArrayList<>();
        if (config.getConfigDetails() != null) {
            for (HotPCConfigDetail detail : config.getConfigDetails()) {
                Product product = detail.getProduct();
                if (product != null) {
                    Map<String, Object> componentData = new HashMap<>();
                    componentData.put("product", product);
                    componentData.put("category", product.getCategory());
                    
                    // Lấy giá hiện tại của sản phẩm
                    BigDecimal componentPrice = productService.getCurrentPrice(product)
                            .map(ProductPrice::getPrice)
                            .orElse(BigDecimal.ZERO);
                    componentData.put("price", componentPrice);
                    
                    // Lấy hình ảnh chính
                    String imageUrl = product.getMainImageUrl();
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        try {
                            if (product.getImages() != null && !product.getImages().isEmpty()) {
                                imageUrl = product.getImages().get(0).getUrl();
                            }
                        } catch (Exception e) {
                            // Lazy loading failed
                        }
                    }
                    // Xử lý image URL
                    String finalImageUrl = imageUrl != null && !imageUrl.isEmpty() 
                            ? imageUrl : "https://via.placeholder.com/300x300?text=No+Image";
                    componentData.put("imageUrl", ImageUrlUtils.convertToDirectImageUrl(finalImageUrl));
                    
                    components.add(componentData);
                }
            }
        }
        
        model.addAttribute("config", config);
        model.addAttribute("components", components);
        model.addAttribute("pageTitle", config.getConfigName());
        
        return "user/config-detail";
    }

    /**
     * Xem tất cả cấu hình PC Hot
     */
    @GetMapping("/configs")
    public String viewAllConfigs(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "cpuId", required = false) Long cpuId,
            @RequestParam(value = "minPrice", required = false) String minPriceStr,
            @RequestParam(value = "maxPrice", required = false) String maxPriceStr,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Parse price parameters
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        try {
            if (minPriceStr != null && !minPriceStr.trim().isEmpty()) {
                minPrice = new BigDecimal(minPriceStr.trim());
            }
        } catch (NumberFormatException e) {
            // Invalid minPrice, ignore
        }
        try {
            if (maxPriceStr != null && !maxPriceStr.trim().isEmpty()) {
                maxPrice = new BigDecimal(maxPriceStr.trim());
            }
        } catch (NumberFormatException e) {
            // Invalid maxPrice, ignore
        }
        
        // Normalize name parameter
        String searchName = (name != null && !name.trim().isEmpty()) ? name.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, org.springframework.data.domain.Sort.by("configId").ascending());
        
        // Get filtered configs with pagination
        Page<HotPCConfig> hotConfigPage = hotPCConfigRepository.findWithFiltersIncludingCPU(
                searchName,
                cpuId,
                minPrice,
                maxPrice,
                ConfigStatus.ACTIVE,
                pageable
        );
        
        // Get list of CPU products for filter dropdown
        List<Product> cpuProducts = findActiveProductsByCategoryName("Bộ vi xử lý (CPU)");
        
        model.addAttribute("hotConfigPage", hotConfigPage);
        model.addAttribute("hotConfigs", hotConfigPage.getContent());
        model.addAttribute("cpuProducts", cpuProducts);
        model.addAttribute("pageTitle", "Tất cả Cấu hình PC Hot");
        
        // Pass filter values back to view for form persistence
        model.addAttribute("filterName", searchName != null ? searchName : "");
        model.addAttribute("filterCpuId", cpuId);
        model.addAttribute("filterMinPrice", minPrice != null ? minPrice.toString() : "");
        model.addAttribute("filterMaxPrice", maxPrice != null ? maxPrice.toString() : "");
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = hotConfigPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "user/configs-list";
    }

    /**
     * Xem tất cả sản phẩm
     */
    @GetMapping("/products")
    public String viewAllProducts(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "minPrice", required = false) String minPriceStr,
            @RequestParam(value = "maxPrice", required = false) String maxPriceStr,
            Model model) {
        
        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);
        
        // Parse price parameters
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        try {
            if (minPriceStr != null && !minPriceStr.trim().isEmpty()) {
                minPrice = new BigDecimal(minPriceStr.trim());
            }
        } catch (NumberFormatException e) {
            // Invalid minPrice, ignore
        }
        try {
            if (maxPriceStr != null && !maxPriceStr.trim().isEmpty()) {
                maxPrice = new BigDecimal(maxPriceStr.trim());
            }
        } catch (NumberFormatException e) {
            // Invalid maxPrice, ignore
        }
        
        // Normalize name parameter
        String searchName = (name != null && !name.trim().isEmpty()) ? name.trim() : null;
        
        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("productId").ascending());
        
        // Lấy danh sách sản phẩm active với filter và phân trang
        Page<Product> productPage;
        if (searchName != null || categoryId != null || minPrice != null || maxPrice != null) {
            // Có filter, sử dụng method filter với phân trang
            productPage = productRepository.findActiveProductsWithFilters(
                    ProductStatus.ACTIVE,
                    CategoryStatus.ACTIVE,
                    categoryId,
                    searchName,
                    minPrice,
                    maxPrice,
                    pageable
            );
        } else {
            // Không có filter, lấy tất cả với phân trang
            productPage = productRepository.findByStatusAndCategory_Status(
                    ProductStatus.ACTIVE,
                    CategoryStatus.ACTIVE,
                    pageable
            );
        }
        
        // Lấy giá hiện tại cho mỗi sản phẩm và tạo DTO
        List<Map<String, Object>> productsWithPrice = productPage.getContent().stream()
                .map(product -> {
                    Map<String, Object> productData = new HashMap<>();
                    productData.put("product", product);
                    
                    // Lấy giá hiện tại
                    productService.getCurrentPrice(product).ifPresent(price -> {
                        productData.put("currentPrice", price.getPrice());
                    });
                    
                    // Lấy hình ảnh chính hoặc hình ảnh đầu tiên
                    String imageUrl = product.getMainImageUrl();
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        try {
                            if (product.getImages() != null && !product.getImages().isEmpty()) {
                                ProductImage firstImage = product.getImages().get(0);
                                if (firstImage != null && firstImage.getUrl() != null) {
                                    imageUrl = firstImage.getUrl();
                                }
                            }
                        } catch (Exception e) {
                            // Nếu lazy loading fails, sử dụng placeholder
                        }
                    }
                    // Xử lý image URL
                    String finalImageUrl = imageUrl != null && !imageUrl.isEmpty() ? imageUrl : "https://via.placeholder.com/300x300?text=No+Image";
                    productData.put("imageUrl", ImageUrlUtils.convertToDirectImageUrl(finalImageUrl));
                    
                    return productData;
                })
                .collect(Collectors.toList());
        
        // Lấy danh sách categories active để hiển thị trong filter
        List<Category> allCategories = categoryRepository.findByStatus(CategoryStatus.ACTIVE);
        
        model.addAttribute("products", productsWithPrice);
        model.addAttribute("productPage", productPage);
        model.addAttribute("allCategories", allCategories);
        model.addAttribute("pageTitle", "Tất cả Sản phẩm");
        
        // Pass filter values back to view for form persistence
        model.addAttribute("filterName", searchName != null ? searchName : "");
        model.addAttribute("filterCategoryId", categoryId);
        model.addAttribute("filterMinPrice", minPrice != null ? minPrice.toString() : "");
        model.addAttribute("filterMaxPrice", maxPrice != null ? maxPrice.toString() : "");
        model.addAttribute("currentSize", size);
        
        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = productPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }
        
        return "user/products-list";
    }

    /**
     * Hiển thị trang chỉnh sửa thông tin cá nhân
     */
    @GetMapping("/user/profile")
    public String showProfile(@AuthenticationPrincipal User user, Model model) {
        if (user == null) {
            return "redirect:/user/login";
        }
        
        // Reload user from database to get latest data
        Optional<User> userOpt = userRepository.findById(user.getUserId());
        if (userOpt.isEmpty()) {
            return "redirect:/user/login";
        }
        
        model.addAttribute("user", userOpt.get());
        model.addAttribute("pageTitle", "Thông tin tài khoản");
        return "user/profile";
    }

    /**
     * Xử lý cập nhật thông tin cá nhân
     */
    @PostMapping("/user/profile")
    public String updateProfile(@AuthenticationPrincipal User currentUser,
                               @ModelAttribute("user") User updatedUser,
                               @RequestParam(value = "newPassword", required = false) String newPassword,
                               @RequestParam(value = "confirmPassword", required = false) String confirmPassword,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        
        if (currentUser == null) {
            return "redirect:/user/login";
        }
        
        // Reload user from database
        Optional<User> userOpt = userRepository.findById(currentUser.getUserId());
        if (userOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản.");
            return "redirect:/user/login";
        }
        
        User user = userOpt.get();
        
        // Validation
        if (updatedUser.getFullName() == null || updatedUser.getFullName().trim().isEmpty()) {
            model.addAttribute("errorMessage", "Họ và tên không được để trống.");
            model.addAttribute("user", user);
            model.addAttribute("pageTitle", "Thông tin tài khoản");
            return "user/profile";
        }
        
        // Kiểm tra email trùng (nếu đổi email)
        if (updatedUser.getEmail() != null && !updatedUser.getEmail().equals(user.getEmail())) {
            Optional<User> existingUserByEmail = userRepository.findByEmail(updatedUser.getEmail());
            if (existingUserByEmail.isPresent() && !existingUserByEmail.get().getUserId().equals(user.getUserId())) {
                model.addAttribute("errorMessage", "Email này đã được sử dụng. Vui lòng chọn email khác.");
                model.addAttribute("user", user);
                model.addAttribute("pageTitle", "Thông tin tài khoản");
                return "user/profile";
            }
        }
        
        // Kiểm tra số điện thoại trùng (nếu đổi số điện thoại)
        if (updatedUser.getPhoneNumber() != null && !updatedUser.getPhoneNumber().trim().isEmpty() 
            && !updatedUser.getPhoneNumber().equals(user.getPhoneNumber())) {
            Optional<User> existingUserByPhone = userRepository.findByPhoneNumber(updatedUser.getPhoneNumber());
            if (existingUserByPhone.isPresent() && !existingUserByPhone.get().getUserId().equals(user.getUserId())) {
                model.addAttribute("errorMessage", "Số điện thoại này đã được sử dụng. Vui lòng sử dụng số điện thoại khác.");
                model.addAttribute("user", user);
                model.addAttribute("pageTitle", "Thông tin tài khoản");
                return "user/profile";
            }
        }
        
        // Xử lý đổi mật khẩu (nếu có)
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            if (newPassword.length() < 6) {
                model.addAttribute("errorMessage", "Mật khẩu phải có ít nhất 6 ký tự.");
                model.addAttribute("user", user);
                model.addAttribute("pageTitle", "Thông tin tài khoản");
                return "user/profile";
            }
            
            if (!newPassword.equals(confirmPassword)) {
                model.addAttribute("errorMessage", "Mật khẩu xác nhận không khớp.");
                model.addAttribute("user", user);
                model.addAttribute("pageTitle", "Thông tin tài khoản");
                return "user/profile";
            }
            
            user.setPasswordHash(passwordEncoder.encode(newPassword));
        }
        
        // Cập nhật thông tin
        user.setFullName(updatedUser.getFullName());
        if (updatedUser.getEmail() != null && !updatedUser.getEmail().trim().isEmpty()) {
            user.setEmail(updatedUser.getEmail());
        }
        if (updatedUser.getPhoneNumber() != null && !updatedUser.getPhoneNumber().trim().isEmpty()) {
            user.setPhoneNumber(updatedUser.getPhoneNumber());
        }
        if (updatedUser.getAddress() != null) {
            user.setAddress(updatedUser.getAddress());
        }
        
        try {
            userRepository.save(user);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thông tin thành công!");
            return "redirect:/user/profile";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Có lỗi xảy ra khi cập nhật: " + e.getMessage());
            model.addAttribute("user", user);
            model.addAttribute("pageTitle", "Thông tin tài khoản");
            return "user/profile";
        }
    }

    /**
     * Hiển thị form cấu hình PC cho user
     */
    @GetMapping("/pc-builder")
    public String showPCBuilderForm(Model model) {
        // Lấy danh sách sản phẩm theo từng Category
        Map<String, List<Product>> productsByCategory = new HashMap<>();
        productsByCategory.put("CPU", findActiveProductsByCategoryName("Bộ vi xử lý (CPU)"));
        productsByCategory.put("Mainboard", findActiveProductsByCategoryName("Bo mạch chủ (Mainboard)"));
        productsByCategory.put("RAM", findActiveProductsByCategoryName("Bộ nhớ RAM (RAM)"));
        productsByCategory.put("Storage", findActiveProductsByCategoryName("Ổ cứng (Storage)"));
        productsByCategory.put("GPU", findActiveProductsByCategoryName("Card đồ họa (GPU)"));
        model.addAttribute("productsByCategory", productsByCategory);

        model.addAttribute("pageTitle", "Lắp ráp PC");
        
        // Tạo map DTO chứa thông tin sản phẩm cần thiết
        Map<Long, PCBuilderProductDTO> productDetails = new HashMap<>();
        
        productsByCategory.values().forEach(products -> {
            products.forEach(product -> {
                // Lấy giá hiện tại của sản phẩm
                BigDecimal price = productService.getCurrentPrice(product)
                        .map(ProductPrice::getPrice)
                        .orElse(BigDecimal.ZERO);
                
                // Lấy main image URL
                String mainImageUrl = product.getMainImageUrl();
                if (mainImageUrl == null || mainImageUrl.isEmpty()) {
                    // Fallback: lấy ảnh đầu tiên từ danh sách images nếu có
                    try {
                        if (product.getImages() != null && !product.getImages().isEmpty()) {
                            mainImageUrl = product.getImages().get(0).getUrl();
                        }
                    } catch (Exception e) {
                        // Lazy loading failed, ignore
                    }
                }
                if (mainImageUrl != null && !mainImageUrl.isEmpty()) {
                    mainImageUrl = ImageUrlUtils.convertToDirectImageUrl(mainImageUrl);
                }
                
                // Tạo DTO
                PCBuilderProductDTO dto = PCBuilderProductDTO.builder()
                        .productId(product.getProductId())
                        .productName(product.getProductName())
                        .mainImageUrl(mainImageUrl != null ? mainImageUrl : "")
                        .socket(product.getSocket() != null ? product.getSocket() : "")
                        .memoryType(product.getMemoryType() != null ? product.getMemoryType() : "")
                        .storageInterface(product.getStorageInterface() != null ? product.getStorageInterface() : "")
                        .m2Slots(product.getM2Slots() != null ? product.getM2Slots() : 0)
                        .sataPorts(product.getSataPorts() != null ? product.getSataPorts() : 0)
                        .price(price)
                        .build();
                
                productDetails.put(product.getProductId(), dto);
            });
        });
        
        model.addAttribute("productDetails", productDetails);

        return "user/create-pcconfig";
    }

    /**
     * Thêm cấu hình PC vào giỏ hàng hoặc mua ngay
     */
    @PostMapping("/pc-builder/add-to-cart")
    public String addPCBuilderConfigToCart(@RequestParam(value = "CPU", required = false) String cpu,
                                          @RequestParam(value = "Mainboard", required = false) String mainboard,
                                          @RequestParam(value = "RAM", required = false) String ram,
                                          @RequestParam(value = "Storage", required = false) String storage,
                                          @RequestParam(value = "GPU", required = false) String gpu,
                                          @RequestParam(value = "buyNow", required = false) String buyNow,
                                          HttpSession session,
                                          RedirectAttributes redirectAttributes) {
        Map<String, Long> config = new HashMap<>();
        
        // Debug: Log received data
        System.out.println("Received CPU: " + cpu);
        System.out.println("Received Mainboard: " + mainboard);
        System.out.println("Received RAM: " + ram);
        System.out.println("Received Storage: " + storage);
        System.out.println("Received GPU: " + gpu);
        System.out.println("Received buyNow: " + buyNow);
        
        // Lấy cấu hình từ form
        Map<String, String> products = new HashMap<>();
        if (cpu != null && !cpu.isEmpty()) products.put("CPU", cpu);
        if (mainboard != null && !mainboard.isEmpty()) products.put("Mainboard", mainboard);
        if (ram != null && !ram.isEmpty()) products.put("RAM", ram);
        if (storage != null && !storage.isEmpty()) products.put("Storage", storage);
        if (gpu != null && !gpu.isEmpty()) products.put("GPU", gpu);
        
        for (Map.Entry<String, String> entry : products.entrySet()) {
            try {
                Long productId = Long.parseLong(entry.getValue());
                if (productId > 0) {
                    config.put(entry.getKey(), productId);
                }
            } catch (NumberFormatException e) {
                // Bỏ qua các giá trị không hợp lệ
                System.out.println("Invalid productId: " + entry.getValue());
            }
        }
        
        System.out.println("Parsed config: " + config);
        
        if (config.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chưa có cấu hình nào được chọn. Vui lòng chọn linh kiện trước.");
            return "redirect:/pc-builder";
        }

        try {
            if (buyNow != null && buyNow.equals("true")) {
                // Mua ngay: Redirect đến checkout với danh sách sản phẩm (không thêm vào giỏ hàng)
                StringBuilder productIds = new StringBuilder();
                for (Long productId : config.values()) {
                    if (productIds.length() > 0) {
                        productIds.append(",");
                    }
                    productIds.append(productId);
                }
                return "redirect:/user/checkout/buy-now-pc-config?productIds=" + productIds.toString();
            } else {
                // Thêm vào giỏ hàng: Thêm từng sản phẩm vào giỏ hàng
                System.out.println("Adding products to cart: " + config.values());
                for (Long productId : config.values()) {
                    try {
                        System.out.println("Adding productId: " + productId);
                        sessionCartService.addToCart(session, productId, 1);
                        System.out.println("Successfully added productId: " + productId);
                    } catch (Exception e) {
                        System.err.println("Error adding productId " + productId + ": " + e.getMessage());
                        e.printStackTrace();
                    }
                }
                redirectAttributes.addFlashAttribute("successMessage", "Đã thêm cấu hình PC vào giỏ hàng!");
                return "redirect:/user/cart";
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/pc-builder";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi thêm vào giỏ hàng: " + e.getMessage());
            return "redirect:/pc-builder";
        }
    }

    /**
     * Tìm danh sách sản phẩm đang ACTIVE theo tên Category
     */
    private List<Product> findActiveProductsByCategoryName(String categoryName) {
        Optional<Category> categoryOpt = categoryRepository.findByCategoryName(categoryName);
        if (categoryOpt.isPresent()) {
            return productRepository.findByCategoryAndStatus(categoryOpt.get(), ProductStatus.ACTIVE);
        }
        return List.of();
    }
}

