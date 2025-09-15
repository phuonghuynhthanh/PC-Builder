package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Định nghĩa vai trò của người dùng trong hệ thống
 */
public enum RoleType {
    /**
     * Quản trị viên, có toàn quyền
     */
    ADMIN("ADMIN", "Quản trị viên"),

    /**
     * Khách hàng đã đăng ký
     */
    CUSTOMER("CUSTOMER", "Khách hàng"),

    /**
     * Nhân viên, có quyền xem và xác nhận phiếu nhập
     */
    EMPLOYEE("EMPLOYEE", "Nhân viên");

    private final String code;
    private final String displayName;

    RoleType(String code, String displayName) {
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
    public static RoleType fromCode(String code) {
        for (RoleType role : RoleType.values()) {
            if (role.code.equals(code)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy RoleType với code: " + code);
    }
}