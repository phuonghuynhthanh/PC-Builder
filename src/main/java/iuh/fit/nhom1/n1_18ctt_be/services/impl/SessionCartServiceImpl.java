package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.dtos.SessionCartItem;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfig;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfigDetail;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductImage;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.HotPCConfigRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductImageRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductPriceRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import iuh.fit.nhom1.n1_18ctt_be.services.SessionCartService;
import iuh.fit.nhom1.n1_18ctt_be.utils.ImageUrlUtils;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SessionCartServiceImpl implements SessionCartService {

    private static final String CART_SESSION_KEY = "cart";
    private static final String CART_COUNT_SESSION_KEY = "cartItemCount";

    private final ProductRepository productRepository;
    private final ProductService productService;
    private final ProductPriceRepository productPriceRepository;
    private final ProductImageRepository productImageRepository;
    private final HotPCConfigRepository hotPCConfigRepository;

    @Override
    public void addToCart(HttpSession session, Long productId, int quantity) {
        // Validate product
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm không tồn tại");
        }

        Product product = productOpt.get();
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException("Sản phẩm không khả dụng");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }

        if (quantity > product.getStockQuantity()) {
            throw new IllegalArgumentException("Số lượng vượt quá tồn kho. Tồn kho hiện tại: " + product.getStockQuantity());
        }

        // Get price
        Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
        if (priceOpt.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm chưa có giá");
        }

        BigDecimal price = priceOpt.get().getPrice();

        // Get cart from session
        @SuppressWarnings("unchecked")
        Map<Long, SessionCartItem> cart = (Map<Long, SessionCartItem>) session.getAttribute(CART_SESSION_KEY);
        if (cart == null) {
            cart = new HashMap<>();
            session.setAttribute(CART_SESSION_KEY, cart);
        }

        // Check if product already in cart
        if (cart.containsKey(productId)) {
            SessionCartItem existingItem = cart.get(productId);
            int newQuantity = existingItem.getQuantity() + quantity;
            if (newQuantity > product.getStockQuantity()) {
                throw new IllegalArgumentException("Tổng số lượng vượt quá tồn kho. Tồn kho hiện tại: " + product.getStockQuantity());
            }
            existingItem.setQuantity(newQuantity);
        } else {
            // Create new cart item
            String imageUrl = getProductImageUrl(product);
            SessionCartItem cartItem = SessionCartItem.builder()
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .sku(product.getSku())
                    .price(price)
                    .quantity(quantity)
                    .imageUrl(imageUrl)
                    .stockQuantity(product.getStockQuantity())
                    .build();
            cart.put(productId, cartItem);
        }

        // Update cart count cache
        updateCartCountCache(session);
    }

    @Override
    public void removeFromCart(HttpSession session, Long productId) {
        @SuppressWarnings("unchecked")
        Map<Long, SessionCartItem> cart = (Map<Long, SessionCartItem>) session.getAttribute(CART_SESSION_KEY);
        if (cart != null) {
            cart.remove(productId);
            if (cart.isEmpty()) {
                session.removeAttribute(CART_SESSION_KEY);
            }
            updateCartCountCache(session);
        }
    }

    @Override
    public void updateQuantity(HttpSession session, Long productId, int quantity) {
        if (quantity <= 0) {
            removeFromCart(session, productId);
            return;
        }

        @SuppressWarnings("unchecked")
        Map<Long, SessionCartItem> cart = (Map<Long, SessionCartItem>) session.getAttribute(CART_SESSION_KEY);
        if (cart == null || !cart.containsKey(productId)) {
            throw new IllegalArgumentException("Sản phẩm không có trong giỏ hàng");
        }

        SessionCartItem item = cart.get(productId);
        if (quantity > item.getStockQuantity()) {
            throw new IllegalArgumentException("Số lượng vượt quá tồn kho. Tồn kho hiện tại: " + item.getStockQuantity());
        }

        item.setQuantity(quantity);
        updateCartCountCache(session);
    }

    @Override
    public List<SessionCartItem> getCartItems(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<Long, SessionCartItem> cart = (Map<Long, SessionCartItem>) session.getAttribute(CART_SESSION_KEY);
        if (cart == null || cart.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(cart.values());
    }

    @Override
    public BigDecimal getCartTotal(HttpSession session) {
        List<SessionCartItem> items = getCartItems(session);
        return items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public int getCartItemCount(HttpSession session) {
        Integer cachedCount = (Integer) session.getAttribute(CART_COUNT_SESSION_KEY);
        if (cachedCount != null) {
            return cachedCount;
        }

        List<SessionCartItem> items = getCartItems(session);
        int count = items.stream()
                .mapToInt(SessionCartItem::getQuantity)
                .sum();
        session.setAttribute(CART_COUNT_SESSION_KEY, count);
        return count;
    }

    @Override
    public void clearCart(HttpSession session) {
        session.removeAttribute(CART_SESSION_KEY);
        session.removeAttribute(CART_COUNT_SESSION_KEY);
    }

    @Override
    public void addConfigToCart(HttpSession session, Long configId) {
        // Get config from repository
        Optional<HotPCConfig> configOpt = hotPCConfigRepository.findById(configId);
        if (configOpt.isEmpty()) {
            throw new IllegalArgumentException("Cấu hình không tồn tại");
        }

        HotPCConfig config = configOpt.get();
        
        // Check if config is active
        if (config.getStatus() != ConfigStatus.ACTIVE) {
            throw new IllegalArgumentException("Cấu hình này hiện không khả dụng");
        }

        // Check if config has details
        if (config.getConfigDetails() == null || config.getConfigDetails().isEmpty()) {
            throw new IllegalArgumentException("Cấu hình này chưa có linh kiện nào");
        }

        // Collect errors for products that can't be added
        List<String> errors = new ArrayList<>();
        int successCount = 0;

        // Add each product from config to cart
        for (HotPCConfigDetail detail : config.getConfigDetails()) {
            Product product = detail.getProduct();
            if (product == null) {
                continue;
            }

            try {
                // Use existing addToCart method which handles all validations
                addToCart(session, product.getProductId(), 1);
                successCount++;
            } catch (IllegalArgumentException e) {
                errors.add(product.getProductName() + ": " + e.getMessage());
            } catch (Exception e) {
                errors.add(product.getProductName() + ": Có lỗi xảy ra khi thêm vào giỏ hàng");
            }
        }

        // If no products were added successfully, throw error
        if (successCount == 0) {
            String errorMessage = "Không thể thêm sản phẩm nào vào giỏ hàng. ";
            if (!errors.isEmpty()) {
                errorMessage += String.join("; ", errors);
            }
            throw new IllegalArgumentException(errorMessage);
        }

        // If some products failed, throw error with details
        if (!errors.isEmpty()) {
            String errorMessage = String.format("Đã thêm %d sản phẩm vào giỏ hàng. Một số sản phẩm không thể thêm: %s", 
                    successCount, String.join("; ", errors));
            throw new IllegalArgumentException(errorMessage);
        }
    }

    private void updateCartCountCache(HttpSession session) {
        List<SessionCartItem> items = getCartItems(session);
        int count = items.stream()
                .mapToInt(SessionCartItem::getQuantity)
                .sum();
        session.setAttribute(CART_COUNT_SESSION_KEY, count);
    }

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

