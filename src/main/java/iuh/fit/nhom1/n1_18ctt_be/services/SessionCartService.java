package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.dtos.SessionCartItem;
import jakarta.servlet.http.HttpSession;

import java.math.BigDecimal;
import java.util.List;

public interface SessionCartService {
    void addToCart(HttpSession session, Long productId, int quantity);
    
    void removeFromCart(HttpSession session, Long productId);
    
    void updateQuantity(HttpSession session, Long productId, int quantity);
    
    List<SessionCartItem> getCartItems(HttpSession session);
    
    BigDecimal getCartTotal(HttpSession session);
    
    int getCartItemCount(HttpSession session);
    
    void clearCart(HttpSession session);
    
    void addConfigToCart(HttpSession session, Long configId);
}

