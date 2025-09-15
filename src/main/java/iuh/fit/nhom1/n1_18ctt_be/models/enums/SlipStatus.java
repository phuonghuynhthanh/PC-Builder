package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Trạng thái của một phiếu nhập hàng (ImportSlip)
 */
public enum SlipStatus {
    /**
     * Mới tạo, chưa xác nhận, chưa ảnh hưởng tồn kho
     */
    CREATED("CREATED", "Mới tạo"),

    /**
     * Xác nhận đủ - Xác nhận linh kiện nhập về thực tế đúng với phiếu nhập.
     * Sau trạng thái này chỉ có thể chuyển sang COMPLETED.
     */
    CONFIRMED_FULL("CONFIRMED_FULL", "Xác nhận đủ"),

    /**
     * Xác nhận thiếu - Xác nhận linh kiện nhập về thực tế bị thiếu so với phiếu nhập.
     * Sau trạng thái này chỉ có thể chuyển sang CANCELLED.
     */
    CONFIRMED_PARTIAL("CONFIRMED_PARTIAL", "Xác nhận thiếu"),

    /**
     * Hoàn thành nhập hàng - Đã cộng vào tồn kho (trạng thái cuối cùng, không thể thay đổi).
     * Chỉ có thể đạt được từ CONFIRMED_FULL.
     */
    COMPLETED("COMPLETED", "Hoàn thành"),

    /**
     * Hủy phiếu nhập - Không cộng tồn kho (trạng thái cuối cùng, không thể thay đổi).
     * Có thể đạt được từ CONFIRMED_PARTIAL hoặc CREATED.
     */
    CANCELLED("CANCELLED", "Đã hủy");

    private final String code;
    private final String displayName;

    SlipStatus(String code, String displayName) {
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
    public static SlipStatus fromCode(String code) {
        for (SlipStatus status : SlipStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy SlipStatus với code: " + code);
    }
}