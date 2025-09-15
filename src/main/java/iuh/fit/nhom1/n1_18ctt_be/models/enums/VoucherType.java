package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Loại giảm giá của Voucher
 */
public enum VoucherType {
    /**
     * Giảm theo phần trăm (vd: 10%)
     */
    PERCENT("PERCENT", "Giảm theo phần trăm"),

    /**
     * Giảm một số tiền cố định (vd: 100.000đ)
     */
    FIXED_AMOUNT("FIXED_AMOUNT", "Giảm số tiền cố định");

    private final String code;
    private final String displayName;

    VoucherType(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    /**
     * Lấy mã lưu trong database
     */
    public String getCode() {
        return code;
    }

    /**
     * Lấy tên hiển thị trên màn hình
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Tìm enum theo mã code
     */
    public static VoucherType fromCode(String code) {
        for (VoucherType type : VoucherType.values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy VoucherType với code: " + code);
    }
}