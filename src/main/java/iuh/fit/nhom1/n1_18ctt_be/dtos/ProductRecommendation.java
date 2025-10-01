package iuh.fit.nhom1.n1_18ctt_be.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRecommendation {
    private Long productId;
    private String productName;
    private String sku;
    private Double currentPrice;
    private String mainImageUrl;
    private String reason;
    private Integer stockQuantity;
    private String categoryName;
}

