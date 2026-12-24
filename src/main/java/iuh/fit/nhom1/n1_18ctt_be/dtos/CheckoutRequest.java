package iuh.fit.nhom1.n1_18ctt_be.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutRequest {
    
    @NotBlank(message = "Tên người nhận không được để trống")
    @NotNull(message = "Tên người nhận không được để trống")
    private String recipientName;
    
    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    @NotNull(message = "Địa chỉ giao hàng không được để trống")
    private String shippingAddress;
    
    @NotBlank(message = "Số điện thoại không được để trống")
    @NotNull(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^[0-9]{10,11}$", message = "Số điện thoại không hợp lệ")
    private String shippingPhone;
    
    @NotBlank(message = "Vui lòng chọn phương thức thanh toán")
    @NotNull(message = "Vui lòng chọn phương thức thanh toán")
    @Builder.Default
    private String paymentMethod = "COD"; // "COD" hoặc "ONLINE"
    
    private String voucherCode; // Optional
}

