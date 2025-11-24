package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.dtos.CartItemDTO;
import iuh.fit.nhom1.n1_18ctt_be.models.Cart;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import jakarta.servlet.http.HttpSession;

import java.math.BigDecimal;
import java.util.List;

public interface CartService {
    Cart getCartByUser(User user);

    void addProductToCart(User user, Product product, int quantity);

    void removeProductFromCart(User user, Product product);

    void updateProductQuantity(User user, Product product, int quantity);
    
    List<CartItemDTO> getCartItems(User user);
    
    BigDecimal getCartTotal(User user);
    
    int getCartItemCount(User user);
    
    void clearCart(User user);
    
    void addConfigToCart(User user, Long configId);
    
    void addToCart(User user, Long productId, int quantity);
    
    void removeFromCart(User user, Long productId);
    
    void updateQuantity(User user, Long productId, int quantity);
    
    /**
     * Migrate cart items from session to database when user logs in
     * @param user The authenticated user
     * @param session The HTTP session containing cart items
     */
    void migrateSessionCartToDatabase(User user, HttpSession session);
    
    /**
     * Clean up invalid cart items (products that are inactive, deleted, or have no price)
     * @param user The user whose cart should be cleaned
     */
    void cleanupInvalidCartItems(User user);
}