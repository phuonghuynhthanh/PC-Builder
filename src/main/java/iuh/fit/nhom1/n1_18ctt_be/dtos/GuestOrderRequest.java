package iuh.fit.nhom1.n1_18ctt_be.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GuestOrderRequest {
    
    @NotBlank(message = "Số điện thoại không được để trống")
    @NotNull(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^[0-9]{10,11}$", message = "Số điện thoại không hợp lệ")
    private String phoneNumber;
    
    @NotBlank(message = "Tên khách hàng không được để trống")
    @NotNull(message = "Tên khách hàng không được để trống")
    private String fullName;
    
    private String email; // Optional
    
    @NotBlank(message = "Tên người nhận không được để trống")
    @NotNull(message = "Tên người nhận không được để trống")
    private String recipientName;
    
    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    @NotNull(message = "Địa chỉ giao hàng không được để trống")
    private String shippingAddress;
    
    @NotBlank(message = "Số điện thoại người nhận không được để trống")
    @NotNull(message = "Số điện thoại người nhận không được để trống")
    @Pattern(regexp = "^[0-9]{10,11}$", message = "Số điện thoại người nhận không hợp lệ")
    private String shippingPhone;
    
    @NotBlank(message = "Vui lòng chọn phương thức thanh toán")
    @NotNull(message = "Vui lòng chọn phương thức thanh toán")
    private String paymentMethod; // "COD" hoặc "ONLINE"
    
    private String voucherCode; // Optional
    
    // Danh sách sản phẩm trong đơn hàng
    @NotNull(message = "Đơn hàng phải có ít nhất một sản phẩm")
    private List<GuestOrderItem> items;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GuestOrderItem {
        @NotNull(message = "Product ID không được để trống")
        private Long productId;
        
        @NotNull(message = "Số lượng không được để trống")
        private Integer quantity;
    }
}
