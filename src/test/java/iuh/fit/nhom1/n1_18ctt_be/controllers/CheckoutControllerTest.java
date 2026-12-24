package iuh.fit.nhom1.n1_18ctt_be.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductService;
import iuh.fit.nhom1.n1_18ctt_be.services.VoucherService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CheckoutControllerTest {
    @Mock private CartService cartService;
    @Mock private ProductService productService;
    @Mock private ProductRepository productRepository;
    @Mock private VoucherService voucherService;
    @InjectMocks private CheckoutController controller;

    private final User user = new User();

    @BeforeEach
    void setUp() {
        lenient().when(cartService.getCartTotal(user)).thenReturn(new BigDecimal("45650000"));
        lenient().when(voucherService.validateVoucher(eq("GIAM100K"), any())).thenReturn(new Voucher());
        lenient().when(voucherService.calculateDiscount(any(), any())).thenReturn(new BigDecimal("100000"));
    }

    private void price(long id, String amount) {
        Product product = new Product();
        ProductPrice price = new ProductPrice();
        price.setPrice(new BigDecimal(amount));
        when(productRepository.findById(id)).thenReturn(Optional.of(product));
        when(productService.getCurrentPrice(product)).thenReturn(Optional.of(price));
    }

    @Test
    void muaNgay_tinhTheoMonDangMua_khongTheoGioHang() {
        price(3L, "20000000");

        Map<String, Object> result = controller.validateVoucher("GIAM100K", List.of(3L), 2, user);

        assertEquals(new BigDecimal("39900000"), result.get("totalPrice"));
        verify(voucherService).validateVoucher("GIAM100K", new BigDecimal("40000000"));
    }

    @Test
    void muaTuGioHang_dungTongGioHang() {
        Map<String, Object> result = controller.validateVoucher("GIAM100K", null, 1, user);

        assertEquals(new BigDecimal("45550000"), result.get("totalPrice"));
    }

    @Test
    void soLuongSai_hoacMonKhongTonTai_baoLoi() {
        when(productRepository.findById(9L)).thenReturn(Optional.empty());

        assertEquals(false, controller.validateVoucher("GIAM100K", List.of(3L), 0, user).get("success"));
        assertEquals(false, controller.validateVoucher("GIAM100K", List.of(9L), 1, user).get("success"));
    }
}
