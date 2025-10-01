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
public class PCBuilderProductDTO implements Serializable {
    private Long productId;
    private String productName;
    private String mainImageUrl;
    private String socket;
    private String memoryType;
    private String storageInterface;
    private Integer m2Slots;
    private Integer sataPorts;
    private BigDecimal price;
}
