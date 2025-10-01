package iuh.fit.nhom1.n1_18ctt_be.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceHistoryDTO implements Serializable {
    private Long priceId;
    private BigDecimal price;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Long productId;
    private String productName;
    private String sku;
    private String duration; // Thời gian áp dụng giá (ví dụ: "30 ngày 5 giờ")
    private BigDecimal priceChange; // Thay đổi giá so với giá trước đó
    private BigDecimal priceChangePercent; // Phần trăm thay đổi
}
