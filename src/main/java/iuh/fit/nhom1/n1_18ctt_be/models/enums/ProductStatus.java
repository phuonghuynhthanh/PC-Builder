package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của một sản phẩm (Product)
 */
public enum ProductStatus {
    /**
     * Đang được bày bán
     */
    ACTIVE("ACTIVE", "Đang bán"),

    /**
     * Bị ẩn khỏi trang bán hàng (có thể do tạm hết hàng)
     */
    INACTIVE("INACTIVE", "Tạm ẩn"),

    /**
     * Ngừng kinh doanh (sản phẩm cũ, không nhập nữa)
     */
    ARCHIVED("ARCHIVED", "Ngừng kinh doanh");

    private final String code;
    private final String displayName;

    ProductStatus(String code, String displayName) {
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
    public static ProductStatus fromCode(String code) {
        for (ProductStatus status : ProductStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy ProductStatus với code: " + code);
    }
}