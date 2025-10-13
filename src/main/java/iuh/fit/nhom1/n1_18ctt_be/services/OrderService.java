package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.dtos.CheckoutRequest;
import iuh.fit.nhom1.n1_18ctt_be.dtos.GuestOrderRequest;
import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.User;

import java.util.List;

public interface OrderService {
    List<Order> findAllOrders();
    
    /**
     * Tạo đơn hàng từ database cart
     * @param user User đặt hàng
     * @param request Thông tin checkout
     * @return Order đã được tạo
     * @throws IllegalArgumentException nếu validation fail
     */
    Order createOrderFromCart(User user, CheckoutRequest request);
    
    /**
     * Tạo đơn hàng từ một sản phẩm cụ thể (mua ngay) - không bao gồm các sản phẩm trong giỏ hàng
     * @param user User đặt hàng
     * @param productId ID sản phẩm
     * @param quantity Số lượng
     * @param request Thông tin checkout
     * @return Order đã được tạo
     * @throws IllegalArgumentException nếu validation fail
     */
    Order createOrderFromProduct(User user, Long productId, int quantity, CheckoutRequest request);
    
    /**
     * Tạo đơn hàng từ cấu hình PC (mua ngay cấu hình) - không bao gồm các sản phẩm trong giỏ hàng
     * @param user User đặt hàng
     * @param configId ID cấu hình
     * @param request Thông tin checkout
     * @return Order đã được tạo
     * @throws IllegalArgumentException nếu validation fail
     */
    Order createOrderFromConfig(User user, Long configId, CheckoutRequest request);
    
    /**
     * Tạo đơn hàng từ danh sách sản phẩm (mua ngay PC config tự tạo) - không bao gồm các sản phẩm trong giỏ hàng
     * @param user User đặt hàng
     * @param productIds Danh sách ID sản phẩm
     * @param request Thông tin checkout
     * @return Order đã được tạo
     * @throws IllegalArgumentException nếu validation fail
     */
    Order createOrderFromProductIds(User user, List<Long> productIds, CheckoutRequest request);
    
    /**
     * Tạo đơn hàng cho guest (khách hàng tại cửa hàng)
     * @param request Thông tin đơn hàng guest (bao gồm thông tin khách hàng và sản phẩm)
     * @return Order đã được tạo
     * @throws IllegalArgumentException nếu validation fail
     */
    Order createOrderForGuest(GuestOrderRequest request);
}