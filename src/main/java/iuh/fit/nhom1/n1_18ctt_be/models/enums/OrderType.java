package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Loại đơn hàng - Phương thức thanh toán
 */
public enum OrderType {
    /**
     * Thanh toán khi nhận hàng (Cash on Delivery)
     * Luồng: PENDING → CONFIRMED (gọi điện) → PACKING_READY → OUT_FOR_DELIVERY → PAID → COMPLETED
     */
    COD("COD", "Thanh toán khi nhận hàng"),

    /**
     * Thanh toán online qua cổng thanh toán (ví dụ: PayOS)
     * Luồng: PENDING → PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
     */
    ONLINE("ONLINE", "Thanh toán online");

    private final String code;
    private final String displayName;

    OrderType(String code, String displayName) {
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
    public static OrderType fromCode(String code) {
        for (OrderType type : OrderType.values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy OrderType với code: " + code);
    }
}
