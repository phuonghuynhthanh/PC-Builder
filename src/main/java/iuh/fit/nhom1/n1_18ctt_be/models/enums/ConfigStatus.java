package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của một Cấu hình PC hot (HotPCConfig)
 */
public enum ConfigStatus {
    /**
     * Đang hiển thị trên trang chủ
     */
    ACTIVE("ACTIVE", "Đang hiển thị"),

    /**
     * Đang bị ẩn đi
     */
    INACTIVE("INACTIVE", "Đã ẩn");

    private final String code;
    private final String displayName;

    ConfigStatus(String code, String displayName) {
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
    public static ConfigStatus fromCode(String code) {
        for (ConfigStatus status : ConfigStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy ConfigStatus với code: " + code);
    }
}