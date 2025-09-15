package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Vòng đời của một đơn hàng (Order)
 * 
 * Luồng COD: PENDING → CONFIRMED → PACKING_READY → OUT_FOR_DELIVERY → PAID → CONFIRMED_COMPLETION → COMPLETED
 * Luồng ONLINE (tương lai): PENDING → PAYMENT_IN_PROGRESS → PAID → PACKING_READY → OUT_FOR_DELIVERY → COMPLETED
 * Hủy: Bất kỳ trạng thái nào (trước COMPLETED) → CANCELLED
 */
public enum OrderStatus {
    /**
     * Đơn hàng mới tạo, chờ xử lý.
     * Tất cả đơn hàng (COD và ONLINE) đều bắt đầu từ trạng thái này.
     */
    PENDING("PENDING", "Chờ xử lý"),

    /**
     * Người dùng đang ở trang cổng thanh toán (ONLINE).
     * Trạng thái này chỉ dùng cho luồng thanh toán online (sẽ implement sau).
     */
    PAYMENT_IN_PROGRESS("PAYMENT_IN_PROGRESS", "Đang thanh toán"),

    /**
     * Đơn hàng đã được nhân viên gọi điện xác nhận (COD).
     * Bước tiếp theo trong luồng COD sau khi xác nhận thành công.
     */
    CONFIRMED("CONFIRMED", "Đã xác nhận"),

    /**
     * Đang chuẩn bị, đóng gói hàng.
     * Sau khi xác nhận (COD) hoặc thanh toán thành công (ONLINE).
     */
    PACKING_READY("PACKING_READY", "Đang đóng gói"),

    /**
     * Đã bàn giao cho đơn vị vận chuyển.
     * Hàng đã được đóng gói và giao cho shipper.
     */
    OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", "Đang giao cho ĐVVC"),

    /**
     * Đã thanh toán thành công.
     * - COD: Khách hàng đã nhận hàng và thanh toán cho đơn vị vận chuyển
     * - ONLINE: Thanh toán qua cổng thanh toán đã thành công
     */
    PAID("PAID", "Thanh toán"),

    /**
     * Nhân viên đã xác nhận hoàn thành đơn hàng.
     * Trạng thái trung gian giữa PAID và COMPLETED.
     * Chỉ admin mới có thể chuyển từ trạng thái này sang COMPLETED.
     */
    CONFIRMED_COMPLETION("CONFIRMED_COMPLETION", "Xác nhận hoàn thành"),

    /**
     * Đơn hàng đã hoàn tất (đã giao, đã đối soát).
     * Trạng thái cuối cùng, không thể chuyển sang trạng thái khác.
     */
    COMPLETED("COMPLETED", "Hoàn thành"),

    /**
     * Thanh toán online thất bại.
     * Chỉ dùng cho luồng thanh toán online (sẽ implement sau).
     */
    FAILED("FAILED", "Thanh toán thất bại"),

    /**
     * Đơn hàng bị hủy (bởi khách hoặc admin).
     * Có thể hủy từ bất kỳ trạng thái nào trước COMPLETED.
     * Trạng thái cuối cùng, không thể chuyển sang trạng thái khác.
     */
    CANCELLED("CANCELLED", "Đã hủy"),

    /**
     * Đơn hàng thanh toán online hết hạn mà không được thanh toán.
     * Chỉ dùng cho luồng thanh toán online (sẽ implement sau).
     */
    EXPIRED("EXPIRED", "Hết hạn");

    private final String code;
    private final String displayName;

    OrderStatus(String code, String displayName) {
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
    public static OrderStatus fromCode(String code) {
        for (OrderStatus status : OrderStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Không tìm thấy OrderStatus với code: " + code);
    }
}