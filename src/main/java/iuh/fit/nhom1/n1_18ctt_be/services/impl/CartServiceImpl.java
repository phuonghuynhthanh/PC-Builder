package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.dtos.CartItemDTO;
import iuh.fit.nhom1.n1_18ctt_be.dtos.SessionCartItem;
import iuh.fit.nhom1.n1_18ctt_be.models.Cart;
import iuh.fit.nhom1.n1_18ctt_be.models.CartItem;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfig;
import iuh.fit.nhom1.n1_18ctt_be.models.HotPCConfigDetail;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductImage;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.CartItemRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.CartRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.HotPCConfigRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductImageRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import iuh.fit.nhom1.n1_18ctt_be.utils.ImageUrlUtils;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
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
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final ProductImageRepository productImageRepository;
    private final HotPCConfigRepository hotPCConfigRepository;

    @Override
    @Transactional
    public Cart getCartByUser(User user) {
        Optional<Cart> cartOpt = cartRepository.findByUser(user);
        if (cartOpt.isPresent()) {
            return cartOpt.get();
        }
        
        // Create new cart if not exists
        Cart cart = Cart.builder()
                .user(user)
                .cartItems(new ArrayList<>())
                .build();
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public void addProductToCart(User user, Product product, int quantity) {
        // This method is kept for backward compatibility
        // The main implementation is in addToCart
        addToCart(user, product.getProductId(), quantity);
    }

    @Override
    @Transactional
    public void removeProductFromCart(User user, Product product) {
        // This method is kept for backward compatibility
        // The main implementation is in removeFromCart
        removeFromCart(user, product.getProductId());
    }

    @Override
    @Transactional
    public void updateProductQuantity(User user, Product product, int quantity) {
        // This method is kept for backward compatibility
        // The main implementation is in updateQuantity
        updateQuantity(user, product.getProductId(), quantity);
    }

    @Override
    @Transactional
    public void addToCart(User user, Long productId, int quantity) {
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

        // Get or create cart
        Cart cart = getCartByUser(user);

        // Check if product already in cart
        Optional<CartItem> existingItemOpt = cartItemRepository.findByCartAndProduct(cart, product);
        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();
            int newQuantity = existingItem.getQuantity() + quantity;
            if (newQuantity > product.getStockQuantity()) {
                throw new IllegalArgumentException("Tổng số lượng vượt quá tồn kho. Tồn kho hiện tại: " + product.getStockQuantity());
            }
            existingItem.setQuantity(newQuantity);
            cartItemRepository.save(existingItem);
        } else {
            // Create new cart item
            CartItem cartItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(quantity)
                    .build();
            cartItemRepository.save(cartItem);
        }
    }

    @Override
    @Transactional
    public void removeFromCart(User user, Long productId) {
        Cart cart = getCartByUser(user);
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Optional<CartItem> cartItemOpt = cartItemRepository.findByCartAndProduct(cart, productOpt.get());
            cartItemOpt.ifPresent(cartItemRepository::delete);
        }
    }

    @Override
    @Transactional
    public void updateQuantity(User user, Long productId, int quantity) {
        if (quantity <= 0) {
            removeFromCart(user, productId);
            return;
        }

        Cart cart = getCartByUser(user);
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm không tồn tại");
        }

        Product product = productOpt.get();
        
        // Check if product is active
        if (product.getStatus() != ProductStatus.ACTIVE) {
            // Remove inactive product from cart
            Optional<CartItem> cartItemOpt = cartItemRepository.findByCartAndProduct(cart, product);
            cartItemOpt.ifPresent(cartItemRepository::delete);
            throw new IllegalArgumentException("Sản phẩm không khả dụng và đã được xóa khỏi giỏ hàng");
        }
        
        Optional<CartItem> cartItemOpt = cartItemRepository.findByCartAndProduct(cart, product);
        if (cartItemOpt.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm không có trong giỏ hàng");
        }

        CartItem cartItem = cartItemOpt.get();
        if (quantity > product.getStockQuantity()) {
            throw new IllegalArgumentException("Số lượng vượt quá tồn kho. Tồn kho hiện tại: " + product.getStockQuantity());
        }

        cartItem.setQuantity(quantity);
        cartItemRepository.save(cartItem);
    }

    @Override
    public List<CartItemDTO> getCartItems(User user) {
        Cart cart = getCartByUser(user);
        
        // Fetch cart items with products
        List<CartItem> cartItems = cartItemRepository.findByCart(cart);
        
        List<CartItemDTO> cartItemDTOs = new ArrayList<>();
        List<CartItem> invalidItems = new ArrayList<>(); // Track invalid items to remove
        
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            
            // Check if product exists and is active
            if (product == null || product.getStatus() != ProductStatus.ACTIVE) {
                // Mark invalid item for removal
                invalidItems.add(cartItem);
                continue;
            }
            
            // Get current price
            Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
            if (priceOpt.isEmpty()) {
                // Mark invalid item for removal (no price)
                invalidItems.add(cartItem);
                continue;
            }
            
            BigDecimal price = priceOpt.get().getPrice();
            String imageUrl = getProductImageUrl(product);
            
            CartItemDTO dto = CartItemDTO.builder()
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .sku(product.getSku())
                    .price(price)
                    .quantity(cartItem.getQuantity())
                    .imageUrl(imageUrl)
                    .stockQuantity(product.getStockQuantity())
                    .build();
            
            cartItemDTOs.add(dto);
        }
        
        // Remove invalid items from cart
        if (!invalidItems.isEmpty()) {
            cartItemRepository.deleteAll(invalidItems);
        }
        
        return cartItemDTOs;
    }

    @Override
    public BigDecimal getCartTotal(User user) {
        List<CartItemDTO> items = getCartItems(user);
        return items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public int getCartItemCount(User user) {
        List<CartItemDTO> items = getCartItems(user);
        return items.stream()
                .mapToInt(CartItemDTO::getQuantity)
                .sum();
    }

    @Override
    @Transactional
    public void clearCart(User user) {
        Cart cart = getCartByUser(user);
        List<CartItem> cartItems = cartItemRepository.findByCart(cart);
        cartItemRepository.deleteAll(cartItems);
    }

    @Override
    @Transactional
    public void addConfigToCart(User user, Long configId) {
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
                addToCart(user, product.getProductId(), 1);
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

    @Override
    @Transactional
    public void migrateSessionCartToDatabase(User user, HttpSession session) {
        if (session == null) {
            return;
        }

        // Get cart from session
        @SuppressWarnings("unchecked")
        Map<Long, SessionCartItem> sessionCart = (Map<Long, SessionCartItem>) session.getAttribute("cart");
        
        if (sessionCart == null || sessionCart.isEmpty()) {
            return;
        }

        // Get or create cart for user
        Cart cart = getCartByUser(user);

        // Migrate each item from session to database
        for (SessionCartItem sessionItem : sessionCart.values()) {
            try {
                Optional<Product> productOpt = productRepository.findById(sessionItem.getProductId());
                if (productOpt.isEmpty()) {
                    continue; // Skip if product no longer exists
                }

                Product product = productOpt.get();
                
                // Check if product is active
                if (product.getStatus() != ProductStatus.ACTIVE) {
                    continue; // Skip inactive products
                }
                
                // Check if product has price
                Optional<ProductPrice> priceOpt = productService.getCurrentPrice(product);
                if (priceOpt.isEmpty()) {
                    continue; // Skip products without price
                }
                
                // Check if item already exists in database cart
                Optional<CartItem> existingItemOpt = cartItemRepository.findByCartAndProduct(cart, product);
                
                if (existingItemOpt.isPresent()) {
                    // Update quantity if item exists
                    CartItem existingItem = existingItemOpt.get();
                    int newQuantity = existingItem.getQuantity() + sessionItem.getQuantity();
                    // Validate stock
                    if (newQuantity <= product.getStockQuantity() && newQuantity > 0) {
                        existingItem.setQuantity(newQuantity);
                        cartItemRepository.save(existingItem);
                    }
                } else {
                    // Create new cart item
                    // Validate stock and quantity
                    if (sessionItem.getQuantity() > 0 && sessionItem.getQuantity() <= product.getStockQuantity()) {
                        CartItem cartItem = CartItem.builder()
                                .cart(cart)
                                .product(product)
                                .quantity(sessionItem.getQuantity())
                                .build();
                        cartItemRepository.save(cartItem);
                    }
                }
            } catch (Exception e) {
                // Skip items that fail to migrate
                continue;
            }
        }

        // Clear session cart after migration
        session.removeAttribute("cart");
        session.removeAttribute("cartItemCount");
    }

    @Override
    @Transactional
    public void cleanupInvalidCartItems(User user) {
        Cart cart = getCartByUser(user);
        List<CartItem> cartItems = cartItemRepository.findByCart(cart);
        List<CartItem> invalidItems = new ArrayList<>();
        
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            
            // Check if product is null, inactive, or has no price
            if (product == null || 
                product.getStatus() != ProductStatus.ACTIVE ||
                productService.getCurrentPrice(product).isEmpty()) {
                invalidItems.add(cartItem);
            }
        }
        
        // Remove invalid items
        if (!invalidItems.isEmpty()) {
            cartItemRepository.deleteAll(invalidItems);
        }
    }
}
