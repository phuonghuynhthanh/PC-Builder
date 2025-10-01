package iuh.fit.nhom1.n1_18ctt_be.dtos;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutSummary {
    private List<CartItemDTO> cartItems;
    private BigDecimal subtotal;
    private BigDecimal voucherDiscount;
    private BigDecimal totalPrice;
    private Voucher voucher; // null nếu không có voucher
}

