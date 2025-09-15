package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của tài khoản người dùng
 */
public enum UserStatus {
    /**
     * Tài khoản đang hoạt động
     */
    ACTIVE("ACTIVE", "Đang hoạt động"),

    /**
     * Tài khoản đã bị khóa
     */
    INACTIVE("INACTIVE", "Đã khóa"),

    /**
     * Tài khoản mới đăng ký, chờ xác thực (ví dụ: qua email)
     */
    PENDING_VERIFICATION("PENDING_VERIFICATION", "Chờ xác thực");

    private final String code;
    private final String displayName;

    UserStatus(String code, String displayName) {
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
    public static UserStatus fromCode(String code) {
        for (UserStatus status : UserStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy UserStatus với code: " + code);
    }
}