package iuh.fit.nhom1.n1_18ctt_be.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO cho Product để tránh vòng lặp vô hạn khi serialize
 * Chỉ chứa các thông tin cần thiết cho form tạo mới phiếu nhập
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDTO implements Serializable {
    private Long productId;
    private String productName;
    private String sku;
    private String mainImageUrl;
    private Integer stockQuantity;
}
