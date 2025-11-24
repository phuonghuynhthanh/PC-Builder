package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.models.Voucher;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherType;
import iuh.fit.nhom1.n1_18ctt_be.repository.VoucherRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.VoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements VoucherService {

    private final VoucherRepository voucherRepository;

    @Override
    public Voucher validateVoucher(String code, BigDecimal orderTotal) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã voucher không được để trống");
        }

        Optional<Voucher> voucherOpt = voucherRepository.findByCode(code.trim().toUpperCase());
        if (voucherOpt.isEmpty()) {
            throw new IllegalArgumentException("Mã voucher không tồn tại");
        }

        Voucher voucher = voucherOpt.get();

        // Kiểm tra status = ACTIVE
        if (voucher.getStatus() != VoucherStatus.ACTIVE) {
            if (voucher.getStatus() == VoucherStatus.INACTIVE) {
                throw new IllegalArgumentException("Mã voucher đã bị vô hiệu hóa");
            } else if (voucher.getStatus() == VoucherStatus.DEPLETED) {
                throw new IllegalArgumentException("Mã voucher đã hết lượt sử dụng");
            } else if (voucher.getStatus() == VoucherStatus.EXPIRED) {
                throw new IllegalArgumentException("Mã voucher đã hết hạn");
            } else {
                throw new IllegalArgumentException("Mã voucher không khả dụng");
            }
        }

        LocalDateTime now = LocalDateTime.now();

        // Kiểm tra startDate <= now <= endDate
        if (voucher.getStartDate() != null && now.isBefore(voucher.getStartDate())) {
            throw new IllegalArgumentException("Mã voucher chưa có hiệu lực");
        }

        if (voucher.getEndDate() != null && now.isAfter(voucher.getEndDate())) {
            throw new IllegalArgumentException("Mã voucher đã hết hạn");
        }

        // Kiểm tra usageCount < usageLimit
        if (voucher.getUsageCount() >= voucher.getUsageLimit()) {
            throw new IllegalArgumentException("Mã voucher đã hết lượt sử dụng");
        }

        // Kiểm tra minimumOrderValue <= orderTotal
        if (voucher.getMinimumOrderValue() != null && 
            orderTotal.compareTo(voucher.getMinimumOrderValue()) < 0) {
            throw new IllegalArgumentException(
                String.format("Đơn hàng phải có giá trị tối thiểu %s VNĐ", 
                    voucher.getMinimumOrderValue().toString()));
        }

        return voucher;
    }

    @Override
    public BigDecimal calculateDiscount(Voucher voucher, BigDecimal orderTotal) {
        if (voucher == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal discount;

        if (voucher.getDiscountType() == VoucherType.PERCENT) {
            // Giảm theo phần trăm: discount = orderTotal * (value / 100)
            discount = orderTotal.multiply(voucher.getValue())
                    .divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
        } else {
            // Giảm số tiền cố định: discount = value (không vượt quá orderTotal)
            discount = voucher.getValue();
            if (discount.compareTo(orderTotal) > 0) {
                discount = orderTotal;
            }
        }

        // Đảm bảo discount không âm
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            discount = BigDecimal.ZERO;
        }

        return discount;
    }

    @Override
    public Voucher applyVoucher(String code, BigDecimal orderTotal) {
        return validateVoucher(code, orderTotal);
    }
}

