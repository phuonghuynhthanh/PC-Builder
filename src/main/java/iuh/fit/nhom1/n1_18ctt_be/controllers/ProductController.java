package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.Category;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductImage;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.CategoryRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductImageRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductPriceRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.dtos.PriceHistoryDTO;
import iuh.fit.nhom1.n1_18ctt_be.services.CloudinaryService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductPriceService;
import iuh.fit.nhom1.n1_18ctt_be.services.SpecLabelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/admin/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductPriceRepository productPriceRepository;
    private final ProductImageRepository productImageRepository;
    private final CloudinaryService cloudinaryService;
    private final ProductPriceService productPriceService;
    private final SpecLabelService specLabelService;

    private final int DEFAULT_PAGE_SIZE = 10;

    /**
     * Xử lý yêu cầu GET để hiển thị danh sách sản phẩm có phân trang và filter.
     */
    @GetMapping
    public String listProducts(@RequestParam(value = "page", defaultValue = "1") int page,
                               @RequestParam(value = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
                               @RequestParam(value = "categoryId", required = false) Long categoryId,
                               @RequestParam(value = "productName", required = false) String productName,
                               @RequestParam(value = "maxStockQuantity", required = false) Integer maxStockQuantity,
                               @RequestParam(value = "status", required = false) String statusStr,
                               Model model) {

        // Đảm bảo số trang và kích thước trang hợp lệ
        page = Math.max(1, page);
        size = Math.max(1, size);

        // Xử lý filter parameters
        ProductStatus status = null;
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            try {
                status = ProductStatus.fromCode(statusStr.trim());
            } catch (IllegalArgumentException e) {
                // Ignore invalid status
            }
        }
        
        String productNameTrimmed = (productName != null && !productName.trim().isEmpty()) ? productName.trim() : null;

        // Tạo đối tượng Pageable để truy vấn
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("productId").ascending());
        
        // Kiểm tra nếu có bất kỳ filter nào được áp dụng
        boolean hasFilters = categoryId != null || productNameTrimmed != null || 
                           maxStockQuantity != null || status != null;
        
        Page<Product> productPage;
        if (hasFilters) {
            // Sử dụng filter method
            productPage = productRepository.findWithFilters(
                    categoryId, productNameTrimmed, maxStockQuantity, status, pageable);
        } else {
            // Không có filter, lấy tất cả
            productPage = productRepository.findAll(pageable);
        }

        model.addAttribute("productPage", productPage);
        model.addAttribute("productStatuses", ProductStatus.values());
        model.addAttribute("allCategories", categoryRepository.findAll());

        // Giữ lại giá trị filter để hiển thị lại trong form
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("searchProductName", productNameTrimmed);
        model.addAttribute("selectedMaxStockQuantity", maxStockQuantity);
        model.addAttribute("selectedStatus", statusStr);
        model.addAttribute("currentSize", size);

        // Tạo danh sách số trang để hiển thị phân trang
        int totalPages = productPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }

        return "admin/products/list";
    }

    /**
     * Xử lý yêu cầu GET để hiển thị form tạo mới sản phẩm.
     */
    @GetMapping("/new")
    public String showNewProductForm(Model model) {
        Product newProduct = new Product();
        newProduct.setStatus(ProductStatus.ACTIVE);
        newProduct.setStockQuantity(0); // Mặc định tồn kho là 0

        model.addAttribute("product", newProduct);
        model.addAttribute("allCategories", categoryRepository.findAll());
        model.addAttribute("pageTitle", "Thêm mới Sản phẩm");
        model.addAttribute("isEditMode", false);
        model.addAttribute("currentPrice", BigDecimal.ZERO);
        model.addAttribute("productStatuses", ProductStatus.values());
        
        // Thêm dữ liệu cho combobox PC Builder attributes
        model.addAttribute("availableSockets", productRepository.findDistinctSockets());
        model.addAttribute("availableMemoryTypes", productRepository.findDistinctMemoryTypes());
        model.addAttribute("availableStorageInterfaces", productRepository.findDistinctStorageInterfaces());
        model.addAttribute("availableM2Slots", productRepository.findDistinctM2Slots());
        model.addAttribute("availableSataPorts", productRepository.findDistinctSataPorts());
        
        return "admin/products/form";
    }



    /**
     * Xử lý yêu cầu GET để hiển thị form chỉnh sửa sản phẩm hiện có.
     */
    @GetMapping("/edit/{id}")
    public String showEditProductForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            model.addAttribute("product", product);
            model.addAttribute("allCategories", categoryRepository.findAll());
            model.addAttribute("pageTitle", "Chỉnh sửa Sản phẩm");
            model.addAttribute("isEditMode", true);
            model.addAttribute("productStatuses", ProductStatus.values());

            // Lấy giá hiện tại để hiển thị
            BigDecimal currentPrice = productPriceService.getCurrentPrice(product)
                                            .map(ProductPrice::getPrice)
                                            .orElse(BigDecimal.ZERO);
            model.addAttribute("currentPrice", currentPrice);
            model.addAttribute("productStatuses", ProductStatus.values());
            
            // Thêm dữ liệu cho combobox PC Builder attributes
            model.addAttribute("availableSockets", productRepository.findDistinctSockets());
            model.addAttribute("availableMemoryTypes", productRepository.findDistinctMemoryTypes());
            model.addAttribute("availableStorageInterfaces", productRepository.findDistinctStorageInterfaces());
            model.addAttribute("availableM2Slots", productRepository.findDistinctM2Slots());
            model.addAttribute("availableSataPorts", productRepository.findDistinctSataPorts());

            return "admin/products/form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/admin/products";
        }
    }

    /**
     * Xử lý yêu cầu POST để lưu sản phẩm mới hoặc cập nhật sản phẩm hiện có.
     */
    @PostMapping("/save")
    public String saveProduct(@ModelAttribute("product") Product product,
                              @RequestParam("categoryId") Long categoryId,
                              @RequestParam("price") BigDecimal newPrice,
                              @RequestParam(value = "mainImageFile", required = false) MultipartFile mainImageFile,
                              BindingResult bindingResult,
                              RedirectAttributes redirectAttributes, Model model) {

        Optional<Category> categoryOpt = categoryRepository.findById(categoryId);
        if (categoryOpt.isEmpty()) {
            model.addAttribute("errorMessage", "Danh mục không hợp lệ.");
            // Cần load lại form với dữ liệu cũ và lỗi
            model.addAttribute("product", product);
            model.addAttribute("allCategories", categoryRepository.findAll());
            model.addAttribute("pageTitle", (product.getProductId() == null) ? "Thêm mới Sản phẩm" : "Chỉnh sửa Sản phẩm");
            model.addAttribute("isEditMode", product.getProductId() != null);
            model.addAttribute("currentPrice", newPrice);
            model.addAttribute("productStatuses", ProductStatus.values());
            // Thêm dữ liệu cho combobox PC Builder attributes
            model.addAttribute("availableSockets", productRepository.findDistinctSockets());
            model.addAttribute("availableMemoryTypes", productRepository.findDistinctMemoryTypes());
            model.addAttribute("availableStorageInterfaces", productRepository.findDistinctStorageInterfaces());
            model.addAttribute("availableM2Slots", productRepository.findDistinctM2Slots());
            model.addAttribute("availableSataPorts", productRepository.findDistinctSataPorts());
            return "admin/products/form";
        }
        product.setCategory(categoryOpt.get());

        // Kiểm tra trùng SKU
        Optional<Product> productWithSameSku = productRepository.findBySku(product.getSku());
        if (productWithSameSku.isPresent() && (product.getProductId() == null || !productWithSameSku.get().getProductId().equals(product.getProductId()))) {
             model.addAttribute("errorMessage", "SKU '" + product.getSku() + "' đã tồn tại.");
             model.addAttribute("product", product);
             model.addAttribute("allCategories", categoryRepository.findAll());
             model.addAttribute("pageTitle", (product.getProductId() == null) ? "Thêm mới Sản phẩm" : "Chỉnh sửa Sản phẩm");
             model.addAttribute("isEditMode", product.getProductId() != null);
             model.addAttribute("currentPrice", newPrice);
             model.addAttribute("productStatuses", ProductStatus.values());
             // Thêm dữ liệu cho combobox PC Builder attributes
             model.addAttribute("availableSockets", productRepository.findDistinctSockets());
             model.addAttribute("availableMemoryTypes", productRepository.findDistinctMemoryTypes());
             model.addAttribute("availableStorageInterfaces", productRepository.findDistinctStorageInterfaces());
             model.addAttribute("availableM2Slots", productRepository.findDistinctM2Slots());
             model.addAttribute("availableSataPorts", productRepository.findDistinctSataPorts());
             return "admin/products/form";
        }

        try {
            // Xử lý upload ảnh nếu có
            if (mainImageFile != null && !mainImageFile.isEmpty()) {
                try {
                    String imageUrl = cloudinaryService.uploadImage(mainImageFile);
                    product.setMainImageUrl(imageUrl);
                } catch (Exception e) {
                    model.addAttribute("errorMessage", "Lỗi khi upload ảnh: " + e.getMessage());
                    model.addAttribute("product", product);
                    model.addAttribute("allCategories", categoryRepository.findAll());
                    model.addAttribute("pageTitle", (product.getProductId() == null) ? "Thêm mới Sản phẩm" : "Chỉnh sửa Sản phẩm");
                    model.addAttribute("isEditMode", product.getProductId() != null);
                    model.addAttribute("currentPrice", newPrice);
                    model.addAttribute("productStatuses", ProductStatus.values());
                    // Thêm dữ liệu cho combobox PC Builder attributes
                    model.addAttribute("availableSockets", productRepository.findDistinctSockets());
                    model.addAttribute("availableMemoryTypes", productRepository.findDistinctMemoryTypes());
                    model.addAttribute("availableStorageInterfaces", productRepository.findDistinctStorageInterfaces());
                    model.addAttribute("availableM2Slots", productRepository.findDistinctM2Slots());
                    model.addAttribute("availableSataPorts", productRepository.findDistinctSataPorts());
                    return "admin/products/form";
                }
            }
            // Nếu không có file upload nhưng có mainImageUrl từ form, giữ nguyên URL cũ

            // Đảm bảo prices list không bị ảnh hưởng khi save Product
            // Nếu là cập nhật sản phẩm, load lại từ database để tránh ảnh hưởng đến prices
            Product savedProduct;
            if (product.getProductId() != null) {
                // Load product hiện có từ database để giữ nguyên prices list
                Optional<Product> existingProductOpt = productRepository.findById(product.getProductId());
                if (existingProductOpt.isPresent()) {
                    Product productFromDb = existingProductOpt.get();
                    // Cập nhật các trường từ form vào product hiện có
                    productFromDb.setSku(product.getSku());
                    productFromDb.setProductName(product.getProductName());
                    productFromDb.setDescription(product.getDescription());
                    productFromDb.setMainImageUrl(product.getMainImageUrl());
                    productFromDb.setStockQuantity(product.getStockQuantity());
                    productFromDb.setStatus(product.getStatus());
                    productFromDb.setSpecsJson(product.getSpecsJson());
                    productFromDb.setSocket(product.getSocket());
                    productFromDb.setMemoryType(product.getMemoryType());
                    productFromDb.setStorageInterface(product.getStorageInterface());
                    productFromDb.setM2Slots(product.getM2Slots());
                    productFromDb.setSataPorts(product.getSataPorts());
                    productFromDb.setCategory(product.getCategory());
                    // prices list không được cập nhật - giữ nguyên từ database
                    savedProduct = productRepository.save(productFromDb);
                } else {
                    // Nếu không tìm thấy product với ID này, có thể đã bị xóa
                    // Trong trường hợp này, nên báo lỗi thay vì tạo mới
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "Không tìm thấy sản phẩm với ID: " + product.getProductId() + ". Có thể sản phẩm đã bị xóa.");
                    return "redirect:/admin/products";
                }
            } else {
                // Tạo mới sản phẩm
                savedProduct = productRepository.save(product);
            }

            // Xử lý giá: sử dụng service để cập nhật giá
            // Lưu ý: Logic này KHÔNG xóa giá cũ, chỉ đóng giá cũ (set endDate) và tạo giá mới
            productPriceService.updateProductPrice(savedProduct, newPrice);

            // Cập nhật spec-labels.json nếu có specsJson mới
            if (savedProduct.getSpecsJson() != null && !savedProduct.getSpecsJson().trim().isEmpty()) {
                try {
                    specLabelService.updateSpecLabelsFromDatabase();
                } catch (Exception e) {
                    // Log lỗi nhưng không ảnh hưởng đến việc lưu product
                    System.err.println("Lỗi khi cập nhật spec-labels.json: " + e.getMessage());
                }
            }

            String message = (product.getProductId() == null) ? "Tạo mới sản phẩm thành công!" : "Cập nhật sản phẩm thành công!";
            redirectAttributes.addFlashAttribute("successMessage", message);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi khi lưu: " + e.getMessage());
             e.printStackTrace();
        }
        return "redirect:/admin/products";
    }

    /**
     * Xem lịch sử giá của sản phẩm
     */
    @GetMapping("/price-history/{id}")
    public String viewPriceHistory(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/admin/products";
        }

        Product product = productOpt.get();
        List<PriceHistoryDTO> priceHistory = productPriceService.getPriceHistory(product);
        Map<String, Object> priceStatistics = productPriceService.getPriceStatistics(product);

        model.addAttribute("product", product);
        model.addAttribute("priceHistory", priceHistory);
        model.addAttribute("priceStatistics", priceStatistics);
        model.addAttribute("pageTitle", "Lịch sử giá - " + product.getProductName());
        model.addAttribute("bigDecimalZero", BigDecimal.ZERO);

        return "admin/products/price-history";
    }

    /**
     * Xử lý yêu cầu GET để thực hiện xóa mềm (đặt trạng thái thành INACTIVE) cho sản phẩm.
     */
    @GetMapping("/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setStatus(ProductStatus.INACTIVE);
            try {
                productRepository.save(product);
                redirectAttributes.addFlashAttribute("successMessage", "Đã ẩn sản phẩm thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
        }
        return "redirect:/admin/products";
    }

    /**
     * Kích hoạt lại sản phẩm (đặt trạng thái ACTIVE).
     */
    @GetMapping("/activate/{id}")
    public String activateProduct(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setStatus(ProductStatus.ACTIVE);
            try {
                productRepository.save(product);
                redirectAttributes.addFlashAttribute("successMessage", "Đã hiển thị lại sản phẩm thành công!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật trạng thái: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
        }
        return "redirect:/admin/products";
    }

    /**
     * Hiển thị trang quản lý hình ảnh sản phẩm
     */
    @GetMapping("/{id}/images")
    public String manageImages(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/admin/products";
        }

        Product product = productOpt.get();
        List<ProductImage> additionalImages = productImageRepository.findByProduct(product);

        model.addAttribute("product", product);
        model.addAttribute("additionalImages", additionalImages);
        model.addAttribute("pageTitle", "Quản lý hình ảnh - " + product.getProductName());

        return "admin/products/manage-images";
    }

    /**
     * Upload/cập nhật hình ảnh chính của sản phẩm
     */
    @PostMapping("/{id}/images/main")
    public String uploadMainImage(@PathVariable("id") Long id,
                                   @RequestParam("mainImageFile") MultipartFile mainImageFile,
                                   RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/admin/products";
        }

        if (mainImageFile == null || mainImageFile.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn file hình ảnh.");
            return "redirect:/admin/products/" + id + "/images";
        }

        // Validate file type
        String contentType = mainImageFile.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            redirectAttributes.addFlashAttribute("errorMessage", "File phải là hình ảnh (JPG, PNG, etc.).");
            return "redirect:/admin/products/" + id + "/images";
        }

        try {
            Product product = productOpt.get();
            String imageUrl = cloudinaryService.uploadImage(mainImageFile);
            product.setMainImageUrl(imageUrl);
            productRepository.save(product);

            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật hình ảnh chính thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi upload hình ảnh: " + e.getMessage());
            e.printStackTrace();
        }

        return "redirect:/admin/products/" + id + "/images";
    }

    /**
     * Upload hình ảnh phụ của sản phẩm (tối đa 4 hình)
     */
    @PostMapping("/{id}/images/additional")
    public String uploadAdditionalImage(@PathVariable("id") Long id,
                                         @RequestParam("imageFile") MultipartFile imageFile,
                                         RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/admin/products";
        }

        if (imageFile == null || imageFile.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn file hình ảnh.");
            return "redirect:/admin/products/" + id + "/images";
        }

        // Validate file type
        String contentType = imageFile.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            redirectAttributes.addFlashAttribute("errorMessage", "File phải là hình ảnh (JPG, PNG, etc.).");
            return "redirect:/admin/products/" + id + "/images";
        }

        try {
            Product product = productOpt.get();
            
            // Kiểm tra số lượng hình ảnh phụ hiện tại
            List<ProductImage> existingImages = productImageRepository.findByProduct(product);
            if (existingImages.size() >= 4) {
                redirectAttributes.addFlashAttribute("errorMessage", "Đã đạt tối đa 4 hình ảnh phụ. Vui lòng xóa một hình ảnh trước khi thêm mới.");
                return "redirect:/admin/products/" + id + "/images";
            }

            // Upload hình ảnh
            String imageUrl = cloudinaryService.uploadImage(imageFile);
            
            // Tạo ProductImage mới
            ProductImage productImage = ProductImage.builder()
                    .product(product)
                    .url(imageUrl)
                    .build();
            
            productImageRepository.save(productImage);

            redirectAttributes.addFlashAttribute("successMessage", "Thêm hình ảnh phụ thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi upload hình ảnh: " + e.getMessage());
            e.printStackTrace();
        }

        return "redirect:/admin/products/" + id + "/images";
    }

    /**
     * Xóa hình ảnh phụ của sản phẩm
     */
    @PostMapping("/{id}/images/{imageId}/delete")
    public String deleteAdditionalImage(@PathVariable("id") Long id,
                                        @PathVariable("imageId") Long imageId,
                                        RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = productRepository.findById(id);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm với ID: " + id);
            return "redirect:/admin/products";
        }

        Optional<ProductImage> imageOpt = productImageRepository.findById(imageId);
        if (imageOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy hình ảnh với ID: " + imageId);
            return "redirect:/admin/products/" + id + "/images";
        }

        ProductImage image = imageOpt.get();
        
        // Kiểm tra hình ảnh thuộc về sản phẩm này
        if (!image.getProduct().getProductId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Hình ảnh không thuộc về sản phẩm này.");
            return "redirect:/admin/products/" + id + "/images";
        }

        try {
            // Xóa hình ảnh từ database
            productImageRepository.delete(image);
            
            // TODO: Có thể thêm logic xóa ảnh trên Cloudinary nếu cần
            // cloudinaryService.deleteImage(publicId);

            redirectAttributes.addFlashAttribute("successMessage", "Xóa hình ảnh phụ thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi xóa hình ảnh: " + e.getMessage());
            e.printStackTrace();
        }

        return "redirect:/admin/products/" + id + "/images";
    }
}