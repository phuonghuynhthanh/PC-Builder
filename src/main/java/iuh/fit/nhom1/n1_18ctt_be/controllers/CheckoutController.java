package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.CartItemDTO;
import iuh.fit.nhom1.n1_18ctt_be.dtos.CheckoutRequest;
import iuh.fit.nhom1.n1_18ctt_be.dtos.CheckoutSummary;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfig;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfigDetail;
import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductImage;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.HotPCConfigRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductImageRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import iuh.fit.nhom1.n1_18ctt_be.services.OrderService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import iuh.fit.nhom1.n1_18ctt_be.services.VoucherService;
import iuh.fit.nhom1.n1_18ctt_be.utils.ImageUrlUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Controller
@RequestMapping("/user/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private final CartService cartService;
    private final VoucherService voucherService;
    private final OrderService orderService;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final HotPCConfigRepository hotPCConfigRepository;
    private final ProductImageRepository productImageRepository;

    @GetMapping("/buy-now")
    public String showBuyNowCheckoutForm(@RequestParam("productId") Long productId,
                                         @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                                         Model model,
                                         @AuthenticationPrincipal User user,
                                         RedirectAttributes redirectAttributes) {
        // Validate product
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm không tồn tại");
            return "redirect:/home";
        }

        Product product = productOpt.get();
        if (product.getStatus() != iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus.ACTIVE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm không khả dụng");
            return "redirect:/home";
        }

        if (quantity <= 0 || quantity > product.getStockQuantity()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Số lượng không hợp lệ");
            return "redirect:/product/" + productId;
        }

        // Get current price
        Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
        if (priceOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm chưa có giá");
            return "redirect:/product/" + productId;
        }

        BigDecimal unitPrice = priceOpt.get().getPrice();
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

        // Get product image URL
        String imageUrl = getProductImageUrl(product);

        // Create CartItemDTO for display
        CartItemDTO cartItem = CartItemDTO.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .sku(product.getSku())
                .price(unitPrice)
                .quantity(quantity)
                .stockQuantity(product.getStockQuantity())
                .imageUrl(imageUrl)
                .build();

        List<CartItemDTO> cartItems = new ArrayList<>();
        cartItems.add(cartItem);

        // Create CheckoutSummary
        CheckoutSummary summary = CheckoutSummary.builder()
                .cartItems(cartItems)
                .subtotal(subtotal)
                .voucherDiscount(BigDecimal.ZERO)
                .totalPrice(subtotal)
                .voucher(null)
                .build();

        model.addAttribute("checkoutSummary", summary);
        model.addAttribute("checkoutRequest", new CheckoutRequest());
        model.addAttribute("pageTitle", "Thanh toán - Mua ngay");
        model.addAttribute("productId", productId);
        model.addAttribute("quantity", quantity);
        model.addAttribute("isBuyNow", true);

        return "user/checkout";
    }

    @GetMapping("/buy-now-pc-config")
    public String showBuyNowPCConfigCheckoutForm(@RequestParam("productIds") String productIdsStr,
                                                 Model model,
                                                 @AuthenticationPrincipal User user,
                                                 RedirectAttributes redirectAttributes) {
        // Parse productIds từ string (format: "1,2,3,4")
        List<Long> productIds = new ArrayList<>();
        if (productIdsStr != null && !productIdsStr.trim().isEmpty()) {
            String[] ids = productIdsStr.split(",");
            for (String id : ids) {
                try {
                    Long productId = Long.parseLong(id.trim());
                    if (productId > 0) {
                        productIds.add(productId);
                    }
                } catch (NumberFormatException e) {
                    // Bỏ qua các giá trị không hợp lệ
                }
            }
        }

        if (productIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chưa có sản phẩm nào được chọn.");
            return "redirect:/pc-builder";
        }

        // Build CartItemDTO list from product IDs
        List<CartItemDTO> cartItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();

        for (Long productId : productIds) {
            Optional<Product> productOpt = productRepository.findById(productId);
            if (productOpt.isEmpty()) {
                errors.add("Sản phẩm ID " + productId + ": Không tồn tại");
                continue;
            }

            Product product = productOpt.get();

            // Validate product
            if (product.getStatus() != ProductStatus.ACTIVE) {
                errors.add(product.getProductName() + ": Sản phẩm không khả dụng");
                continue;
            }

            if (product.getStockQuantity() < 1) {
                errors.add(product.getProductName() + ": Hết hàng");
                continue;
            }

            // Get current price
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                errors.add(product.getProductName() + ": Sản phẩm chưa có giá");
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();
            subtotal = subtotal.add(unitPrice);

            // Get product image URL
            String imageUrl = getProductImageUrl(product);

            // Create CartItemDTO for display
            CartItemDTO cartItem = CartItemDTO.builder()
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .sku(product.getSku())
                    .price(unitPrice)
                    .quantity(1) // Each component has quantity 1
                    .stockQuantity(product.getStockQuantity())
                    .imageUrl(imageUrl)
                    .build();

            cartItems.add(cartItem);
        }

        // If no valid products, redirect with error
        if (cartItems.isEmpty()) {
            String errorMessage = "Không thể mua cấu hình này. ";
            if (!errors.isEmpty()) {
                errorMessage += String.join("; ", errors);
            }
            redirectAttributes.addFlashAttribute("errorMessage", errorMessage);
            return "redirect:/pc-builder";
        }

        // Show warnings if there are some errors but still have valid products
        if (!errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("warningMessage", 
                "Một số linh kiện không khả dụng: " + String.join("; ", errors));
        }

        // Create CheckoutSummary
        CheckoutSummary summary = CheckoutSummary.builder()
                .cartItems(cartItems)
                .subtotal(subtotal)
                .voucherDiscount(BigDecimal.ZERO)
                .totalPrice(subtotal)
                .voucher(null)
                .build();

        model.addAttribute("checkoutSummary", summary);
        model.addAttribute("checkoutRequest", new CheckoutRequest());
        model.addAttribute("pageTitle", "Thanh toán - Mua ngay cấu hình PC");
        model.addAttribute("productIds", productIdsStr);
        model.addAttribute("isBuyNowPCConfig", true);

        return "user/checkout";
    }

    @GetMapping("/buy-now-config")
    public String showBuyNowConfigCheckoutForm(@RequestParam("configId") Long configId,
                                               Model model,
                                               @AuthenticationPrincipal User user,
                                               RedirectAttributes redirectAttributes) {
        // Validate config
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(configId);
        if (configOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cấu hình không tồn tại");
            return "redirect:/home";
        }

        HotPCConfig config = configOpt.get();
        if (config.getStatus() != ConfigStatus.ACTIVE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cấu hình này hiện không khả dụng");
            return "redirect:/home";
        }

        // Check if config has details
        if (config.getConfigDetails() == null || config.getConfigDetails().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cấu hình này chưa có linh kiện nào");
            return "redirect:/config/" + configId;
        }

        // Build CartItemDTO list from config components
        List<CartItemDTO> cartItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        List<String> errors = new ArrayList<>();

        for (HotPCConfigDetail detail : config.getConfigDetails()) {
            Product product = detail.getProduct();
            if (product == null) {
                continue;
            }

            // Validate product
            if (product.getStatus() != ProductStatus.ACTIVE) {
                errors.add(product.getProductName() + ": Sản phẩm không khả dụng");
                continue;
            }

            if (product.getStockQuantity() < 1) {
                errors.add(product.getProductName() + ": Hết hàng");
                continue;
            }

            // Get current price
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                errors.add(product.getProductName() + ": Sản phẩm chưa có giá");
                continue;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();
            subtotal = subtotal.add(unitPrice);

            // Get product image URL
            String imageUrl = getProductImageUrl(product);

            // Create CartItemDTO for display
            CartItemDTO cartItem = CartItemDTO.builder()
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .sku(product.getSku())
                    .price(unitPrice)
                    .quantity(1) // Each component in config has quantity 1
                    .stockQuantity(product.getStockQuantity())
                    .imageUrl(imageUrl)
                    .build();

            cartItems.add(cartItem);
        }

        // If no valid products, redirect with error
        if (cartItems.isEmpty()) {
            String errorMessage = "Không thể mua cấu hình này. ";
            if (!errors.isEmpty()) {
                errorMessage += String.join("; ", errors);
            }
            redirectAttributes.addFlashAttribute("errorMessage", errorMessage);
            return "redirect:/config/" + configId;
        }

        // Show warnings if there are some errors but still have valid products
        if (!errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("warningMessage", 
                "Một số linh kiện không khả dụng: " + String.join("; ", errors));
        }

        // Create CheckoutSummary
        CheckoutSummary summary = CheckoutSummary.builder()
                .cartItems(cartItems)
                .subtotal(subtotal)
                .voucherDiscount(BigDecimal.ZERO)
                .totalPrice(subtotal)
                .voucher(null)
                .build();

        model.addAttribute("checkoutSummary", summary);
        model.addAttribute("checkoutRequest", new CheckoutRequest());
        model.addAttribute("pageTitle", "Thanh toán - Mua ngay cấu hình");
        model.addAttribute("configId", configId);
        model.addAttribute("isBuyNowConfig", true);

        return "user/checkout";
    }

    @GetMapping
    public String showCheckoutForm(Model model, @AuthenticationPrincipal User user) {
        // Kiểm tra cart không rỗng
        List<CartItemDTO> cartItems = cartService.getCartItems(user);
        if (cartItems == null || cartItems.isEmpty()) {
            return "redirect:/user/cart";
        }

        BigDecimal subtotal = cartService.getCartTotal(user);
        
        // Tạo CheckoutSummary
        CheckoutSummary summary = CheckoutSummary.builder()
                .cartItems(cartItems)
                .subtotal(subtotal)
                .voucherDiscount(BigDecimal.ZERO)
                .totalPrice(subtotal)
                .voucher(null)
                .build();

        model.addAttribute("checkoutSummary", summary);
        model.addAttribute("checkoutRequest", new CheckoutRequest());
        model.addAttribute("pageTitle", "Thanh toán");
        model.addAttribute("isBuyNow", false);

        return "user/checkout";
    }

    /** Tạm tính của các món mua ngay, theo giá hiện tại trong cơ sở dữ liệu. */
    private BigDecimal calculateSubtotal(List<Long> productIds, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Long productId : productIds) {
            BigDecimal price = productRepository.findById(productId)
                    .flatMap(productService::getCurrentPrice)
                    .map(ProductPrice::getPrice)
                    .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không còn bán"));
            subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(quantity)));
        }
        return subtotal;
    }

    @PostMapping("/validate-voucher")
    @ResponseBody
    public Map<String, Object> validateVoucher(@RequestParam("voucherCode") String voucherCode,
                                               @RequestParam(value = "productIds", required = false) List<Long> productIds,
                                               @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                                               @AuthenticationPrincipal User user) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            BigDecimal subtotal = productIds == null || productIds.isEmpty()
                    ? cartService.getCartTotal(user)
                    : calculateSubtotal(productIds, quantity);
            Voucher voucher = voucherService.validateVoucher(voucherCode, subtotal);
            BigDecimal discount = voucherService.calculateDiscount(voucher, subtotal);
            BigDecimal totalPrice = subtotal.subtract(discount);
            if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
                totalPrice = BigDecimal.ZERO;
            }

            response.put("success", true);
            response.put("voucherCode", voucher.getCode());
            response.put("discount", discount);
            response.put("totalPrice", totalPrice);
            response.put("message", "Áp dụng voucher thành công!");
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return response;
    }

    @PostMapping
    public String processCheckout(@Valid @ModelAttribute("checkoutRequest") CheckoutRequest request,
                                  BindingResult bindingResult,
                                  @AuthenticationPrincipal User user,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        // Kiểm tra cart không rỗng
        List<CartItemDTO> cartItems = cartService.getCartItems(user);
        if (cartItems == null || cartItems.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Giỏ hàng trống");
            return "redirect:/user/cart";
        }

        // Validation errors
        if (bindingResult.hasErrors()) {
            log.warn("Validation errors when processing checkout for user {}: {}", 
                user.getUsername(), bindingResult.getAllErrors());
            BigDecimal subtotal = cartService.getCartTotal(user);
            CheckoutSummary summary = CheckoutSummary.builder()
                    .cartItems(cartItems)
                    .subtotal(subtotal)
                    .voucherDiscount(BigDecimal.ZERO)
                    .totalPrice(subtotal)
                    .voucher(null)
                    .build();
            model.addAttribute("checkoutSummary", summary);
            model.addAttribute("pageTitle", "Thanh toán");
            model.addAttribute("isBuyNow", false);
            return "user/checkout";
        }

        try {
            // Log payment method for debugging
            String paymentMethod = request.getPaymentMethod();
            log.info("Processing checkout - Payment method: {}, User: {}", 
                paymentMethod, user.getUsername());
            
            // Validate payment method
            if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
                log.error("Payment method is null or empty for user: {}", user.getUsername());
                throw new IllegalArgumentException("Vui lòng chọn phương thức thanh toán");
            }
            
            // Tạo đơn hàng
            Order order = orderService.createOrderFromCart(user, request);
            
            log.info("Order created successfully - Order ID: {}, Payment method: {}", 
                order.getOrderId(), paymentMethod);
            
            // Nếu là thanh toán ONLINE, redirect đến trang thanh toán Sepay
            if ("ONLINE".equalsIgnoreCase(paymentMethod)) {
                log.info("Redirecting to payment page for order: {}", order.getOrderId());
                return "redirect:/sepay/payment?orderId=" + order.getOrderId();
            }
            
            // Nếu là COD, redirect đến trang xác nhận đơn hàng
            log.info("Redirecting to order confirmation page for order: {}", order.getOrderId());
            redirectAttributes.addFlashAttribute("successMessage", 
                "Đặt hàng thành công! Mã đơn hàng: #" + order.getOrderId());
            return "redirect:/user/orders/" + order.getOrderId();
        } catch (IllegalArgumentException e) {
            log.error("IllegalArgumentException when creating order: {}", e.getMessage(), e);
            // Giữ lại context khi có lỗi validation từ service
            BigDecimal subtotal = cartService.getCartTotal(user);
            CheckoutSummary summary = CheckoutSummary.builder()
                    .cartItems(cartItems)
                    .subtotal(subtotal)
                    .voucherDiscount(BigDecimal.ZERO)
                    .totalPrice(subtotal)
                    .voucher(null)
                    .build();
            model.addAttribute("checkoutSummary", summary);
            model.addAttribute("checkoutRequest", request); // Giữ lại dữ liệu form
            model.addAttribute("pageTitle", "Thanh toán");
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("isBuyNow", false);
            return "user/checkout";
        } catch (Exception e) {
            log.error("Exception when creating order for user {}: {}", 
                user.getUsername(), e.getMessage(), e);
            // Giữ lại context khi có lỗi exception
            BigDecimal subtotal = cartService.getCartTotal(user);
            CheckoutSummary summary = CheckoutSummary.builder()
                    .cartItems(cartItems)
                    .subtotal(subtotal)
                    .voucherDiscount(BigDecimal.ZERO)
                    .totalPrice(subtotal)
                    .voucher(null)
                    .build();
            model.addAttribute("checkoutSummary", summary);
            model.addAttribute("checkoutRequest", request); // Giữ lại dữ liệu form
            model.addAttribute("pageTitle", "Thanh toán");
            model.addAttribute("errorMessage", "Có lỗi xảy ra khi đặt hàng. Vui lòng thử lại.");
            model.addAttribute("isBuyNow", false);
            return "user/checkout";
        }
    }

    @PostMapping("/buy-now")
    public String processBuyNowCheckout(@RequestParam("productId") Long productId,
                                       @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                                       @Valid @ModelAttribute("checkoutRequest") CheckoutRequest request,
                                       BindingResult bindingResult,
                                       @AuthenticationPrincipal User user,
                                       Model model,
                                       RedirectAttributes redirectAttributes) {
        // Validate product
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm không tồn tại");
            return "redirect:/home";
        }

        Product product = productOpt.get();
        if (product.getStatus() != iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus.ACTIVE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm không khả dụng");
            return "redirect:/home";
        }

        if (quantity <= 0 || quantity > product.getStockQuantity()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Số lượng không hợp lệ");
            return "redirect:/product/" + productId;
        }

        // Validation errors
        if (bindingResult.hasErrors()) {
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm chưa có giá");
                return "redirect:/product/" + productId;
            }

            BigDecimal unitPrice = priceOpt.get().getPrice();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

            // Get product image URL
            String imageUrl = getProductImageUrl(product);

            CartItemDTO cartItem = CartItemDTO.builder()
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .sku(product.getSku())
                    .price(unitPrice)
                    .quantity(quantity)
                    .stockQuantity(product.getStockQuantity())
                    .imageUrl(imageUrl)
                    .build();

            List<CartItemDTO> cartItems = new ArrayList<>();
            cartItems.add(cartItem);

            CheckoutSummary summary = CheckoutSummary.builder()
                    .cartItems(cartItems)
                    .subtotal(subtotal)
                    .voucherDiscount(BigDecimal.ZERO)
                    .totalPrice(subtotal)
                    .voucher(null)
                    .build();

            model.addAttribute("checkoutSummary", summary);
            model.addAttribute("pageTitle", "Thanh toán - Mua ngay");
            model.addAttribute("productId", productId);
            model.addAttribute("quantity", quantity);
            model.addAttribute("isBuyNow", true);
            return "user/checkout";
        }

        try {
            // Tạo đơn hàng từ sản phẩm (không bao gồm giỏ hàng)
            Order order = orderService.createOrderFromProduct(user, productId, quantity, request);
            
            // Nếu là thanh toán ONLINE, redirect đến trang thanh toán Sepay
            if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
                return "redirect:/sepay/payment?orderId=" + order.getOrderId();
            }
            
            redirectAttributes.addFlashAttribute("successMessage", 
                "Đặt hàng thành công! Mã đơn hàng: #" + order.getOrderId());
            return "redirect:/user/orders/" + order.getOrderId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/user/checkout/buy-now?productId=" + productId + "&quantity=" + quantity;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Có lỗi xảy ra khi đặt hàng. Vui lòng thử lại.");
            return "redirect:/user/checkout/buy-now?productId=" + productId + "&quantity=" + quantity;
        }
    }

    @PostMapping("/buy-now-pc-config")
    public String processBuyNowPCConfigCheckout(@RequestParam("productIds") String productIdsStr,
                                                 @Valid @ModelAttribute("checkoutRequest") CheckoutRequest request,
                                                 BindingResult bindingResult,
                                                 @AuthenticationPrincipal User user,
                                                 Model model,
                                                 RedirectAttributes redirectAttributes) {
        // Parse productIds từ string
        List<Long> productIds = new ArrayList<>();
        if (productIdsStr != null && !productIdsStr.trim().isEmpty()) {
            String[] ids = productIdsStr.split(",");
            for (String id : ids) {
                try {
                    Long productId = Long.parseLong(id.trim());
                    if (productId > 0) {
                        productIds.add(productId);
                    }
                } catch (NumberFormatException e) {
                    // Bỏ qua các giá trị không hợp lệ
                }
            }
        }

        if (productIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chưa có sản phẩm nào được chọn.");
            return "redirect:/pc-builder";
        }

        // Validation errors - rebuild checkout form
        if (bindingResult.hasErrors()) {
            // Rebuild cart items and summary for display
            List<CartItemDTO> cartItems = new ArrayList<>();
            BigDecimal subtotal = BigDecimal.ZERO;

            for (Long productId : productIds) {
                Optional<Product> productOpt = productRepository.findById(productId);
                if (productOpt.isEmpty() || productOpt.get().getStatus() != ProductStatus.ACTIVE) {
                    continue;
                }

                Product product = productOpt.get();
                Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
                if (priceOpt.isEmpty()) {
                    continue;
                }

                BigDecimal unitPrice = priceOpt.get().getPrice();
                subtotal = subtotal.add(unitPrice);

                // Get product image URL
                String imageUrl = getProductImageUrl(product);

                CartItemDTO cartItem = CartItemDTO.builder()
                        .productId(product.getProductId())
                        .productName(product.getProductName())
                        .sku(product.getSku())
                        .price(unitPrice)
                        .quantity(1)
                        .stockQuantity(product.getStockQuantity())
                        .imageUrl(imageUrl)
                        .build();

                cartItems.add(cartItem);
            }

            CheckoutSummary summary = CheckoutSummary.builder()
                    .cartItems(cartItems)
                    .subtotal(subtotal)
                    .voucherDiscount(BigDecimal.ZERO)
                    .totalPrice(subtotal)
                    .voucher(null)
                    .build();

            model.addAttribute("checkoutSummary", summary);
            model.addAttribute("pageTitle", "Thanh toán - Mua ngay cấu hình PC");
            model.addAttribute("productIds", productIdsStr);
            model.addAttribute("isBuyNowPCConfig", true);
            return "user/checkout";
        }

        try {
            // Tạo đơn hàng từ danh sách sản phẩm (không bao gồm giỏ hàng)
            Order order = orderService.createOrderFromProductIds(user, productIds, request);
            
            // Nếu là thanh toán ONLINE, redirect đến trang thanh toán Sepay
            if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
                return "redirect:/sepay/payment?orderId=" + order.getOrderId();
            }
            
            redirectAttributes.addFlashAttribute("successMessage", 
                "Đặt hàng thành công! Mã đơn hàng: #" + order.getOrderId());
            return "redirect:/user/orders/" + order.getOrderId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/user/checkout/buy-now-pc-config?productIds=" + productIdsStr;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Có lỗi xảy ra khi đặt hàng. Vui lòng thử lại.");
            return "redirect:/user/checkout/buy-now-pc-config?productIds=" + productIdsStr;
        }
    }

    @PostMapping("/buy-now-config")
    public String processBuyNowConfigCheckout(@RequestParam("configId") Long configId,
                                             @Valid @ModelAttribute("checkoutRequest") CheckoutRequest request,
                                             BindingResult bindingResult,
                                             @AuthenticationPrincipal User user,
                                             Model model,
                                             RedirectAttributes redirectAttributes) {
        // Validate config exists
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(configId);
        if (configOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cấu hình không tồn tại");
            return "redirect:/home";
        }

        HotPCConfig config = configOpt.get();
        if (config.getStatus() != ConfigStatus.ACTIVE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cấu hình này hiện không khả dụng");
            return "redirect:/home";
        }

        // Validation errors - rebuild checkout form
        if (bindingResult.hasErrors()) {
            // Rebuild cart items and summary for display
            List<CartItemDTO> cartItems = new ArrayList<>();
            BigDecimal subtotal = BigDecimal.ZERO;

            if (config.getConfigDetails() != null) {
                for (HotPCConfigDetail detail : config.getConfigDetails()) {
                    Product product = detail.getProduct();
                    if (product == null || product.getStatus() != ProductStatus.ACTIVE) {
                        continue;
                    }

                    Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
                    if (priceOpt.isEmpty()) {
                        continue;
                    }

                    BigDecimal unitPrice = priceOpt.get().getPrice();
                    subtotal = subtotal.add(unitPrice);

                    // Get product image URL
                    String imageUrl = getProductImageUrl(product);

                    CartItemDTO cartItem = CartItemDTO.builder()
                            .productId(product.getProductId())
                            .productName(product.getProductName())
                            .sku(product.getSku())
                            .price(unitPrice)
                            .quantity(1)
                            .stockQuantity(product.getStockQuantity())
                            .imageUrl(imageUrl)
                            .build();

                    cartItems.add(cartItem);
                }
            }

            CheckoutSummary summary = CheckoutSummary.builder()
                    .cartItems(cartItems)
                    .subtotal(subtotal)
                    .voucherDiscount(BigDecimal.ZERO)
                    .totalPrice(subtotal)
                    .voucher(null)
                    .build();

            model.addAttribute("checkoutSummary", summary);
            model.addAttribute("pageTitle", "Thanh toán - Mua ngay cấu hình");
            model.addAttribute("configId", configId);
            model.addAttribute("isBuyNowConfig", true);
            return "user/checkout";
        }

        try {
            // Tạo đơn hàng từ cấu hình (không bao gồm giỏ hàng)
            Order order = orderService.createOrderFromConfig(user, configId, request);
            
            // Nếu là thanh toán ONLINE, redirect đến trang thanh toán Sepay
            if ("ONLINE".equalsIgnoreCase(request.getPaymentMethod())) {
                return "redirect:/sepay/payment?orderId=" + order.getOrderId();
            }
            
            redirectAttributes.addFlashAttribute("successMessage", 
                "Đặt hàng thành công! Mã đơn hàng: #" + order.getOrderId());
            return "redirect:/user/orders/" + order.getOrderId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/user/checkout/buy-now-config?configId=" + configId;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Có lỗi xảy ra khi đặt hàng. Vui lòng thử lại.");
            return "redirect:/user/checkout/buy-now-config?configId=" + configId;
        }
    }

    /**
     * Helper method to get product image URL
     * Tries mainImageUrl first, then first image from ProductImage list, then placeholder
     */
    private String getProductImageUrl(Product product) {
        // Try main image URL first
        String imageUrl = product.getMainImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            return ImageUrlUtils.convertToDirectImageUrl(imageUrl);
        }

        // Try to get first image from images list
        try {
            List<ProductImage> images = productImageRepository.findByProduct(product);
            if (!images.isEmpty() && images.get(0).getUrl() != null) {
                return ImageUrlUtils.convertToDirectImageUrl(images.get(0).getUrl());
            }
        } catch (Exception e) {
            // Ignore lazy loading errors
        }

        // Return placeholder
        return "https://via.placeholder.com/300x300?text=No+Image";
    }
}

