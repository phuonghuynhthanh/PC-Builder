package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của một danh mục (Category)
 */
public enum CategoryStatus {
    /**
     * Đang hiển thị cho khách xem
     */
    ACTIVE("ACTIVE", "Đang hoạt động"),

    /**
     * Đang bị ẩn đi
     */
    INACTIVE("INACTIVE", "Đã ẩn");

    private final String code;
    private final String displayName;

    CategoryStatus(String code, String displayName) {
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
    public static CategoryStatus fromCode(String code) {
        for (CategoryStatus status : CategoryStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy CategoryStatus với code: " + code);
    }
}