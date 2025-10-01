package iuh.fit.nhom1.n1_18ctt_be.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionCartItem implements Serializable {
    private Long productId;
    private String productName;
    private String sku;
    private BigDecimal price;
    private int quantity;
    private String imageUrl;
    private int stockQuantity;
}

