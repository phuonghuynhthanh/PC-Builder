package iuh.fit.nhom1.n1_18ctt_be.models.enums;

/**
 * Interface chung cho các enum có code và displayName
 * @param <E> Loại enum
 */
public interface CodeEnum<E extends Enum<E>> {
    /**
     * Lấy mã lưu trong database
     */
    String getCode();

    /**
     * Lấy tên hiển thị trên màn hình
     */
    String getDisplayName();
}
