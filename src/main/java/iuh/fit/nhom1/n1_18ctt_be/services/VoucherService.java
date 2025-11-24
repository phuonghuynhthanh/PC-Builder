package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;

import java.math.BigDecimal;

public interface VoucherService {
    /**
     * Validate voucher code và trả về voucher nếu hợp lệ
     * @param code Mã voucher
     * @param orderTotal Tổng giá trị đơn hàng
     * @return Voucher nếu hợp lệ
     * @throws IllegalArgumentException nếu voucher không hợp lệ
     */
    Voucher validateVoucher(String code, BigDecimal orderTotal);
    
    /**
     * Tính số tiền giảm giá từ voucher
     * @param voucher Voucher đã được validate
     * @param orderTotal Tổng giá trị đơn hàng
     * @return Số tiền giảm giá
     */
    BigDecimal calculateDiscount(Voucher voucher, BigDecimal orderTotal);
    
    /**
     * Validate và trả về voucher nếu hợp lệ (alias cho validateVoucher)
     * @param code Mã voucher
     * @param orderTotal Tổng giá trị đơn hàng
     * @return Voucher nếu hợp lệ
     * @throws IllegalArgumentException nếu voucher không hợp lệ
     */
    Voucher applyVoucher(String code, BigDecimal orderTotal);
}

