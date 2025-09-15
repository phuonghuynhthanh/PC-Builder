package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của một Voucher
 */
public enum VoucherStatus {
    /**
     * Còn hiệu lực và còn lượt sử dụng
     */
    ACTIVE("ACTIVE", "Đang hoạt động"),

    /**
     * Bị quản trị viên vô hiệu hóa thủ công
     */
    INACTIVE("INACTIVE", "Đã vô hiệu hóa"),

    /**
     * Đã hết tổng lượt sử dụng
     */
    DEPLETED("DEPLETED", "Đã hết lượt"),

    /**
     * Đã qua ngày hết hạn
     */
    EXPIRED("EXPIRED", "Đã hết hạn");

    private final String code;
    private final String displayName;

    VoucherStatus(String code, String displayName) {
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
    public static VoucherStatus fromCode(String code) {
        for (VoucherStatus status : VoucherStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy VoucherStatus với code: " + code);
    }
}