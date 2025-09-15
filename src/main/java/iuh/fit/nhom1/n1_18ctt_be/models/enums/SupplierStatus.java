package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của một nhà cung cấp (Supplier)
 */
public enum SupplierStatus {
    /**
     * Đang hợp tác
     */
    ACTIVE("ACTIVE", "Đang hợp tác"),

    /**
     * Đã dừng hợp tác
     */
    INACTIVE("INACTIVE", "Đã dừng hợp tác");

    private final String code;
    private final String displayName;

    SupplierStatus(String code, String displayName) {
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
    public static SupplierStatus fromCode(String code) {
        for (SupplierStatus status : SupplierStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy SupplierStatus với code: " + code);
    }
}