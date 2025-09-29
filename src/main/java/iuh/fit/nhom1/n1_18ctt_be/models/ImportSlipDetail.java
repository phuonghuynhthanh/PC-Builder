package iuh.fit.nhom1.n1_18ctt_be.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "import_slip_details")
public class ImportSlipDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long importDetailId;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal importPrice;

    /**
     * Số lượng thực tế nhập về (do Employee nhập khi xác nhận)
     */
    @Column(nullable = true)
    private Integer actualQuantity;

    /**
     * URL hình ảnh minh chứng (do Employee upload khi xác nhận)
     */
    @Column(length = 500, nullable = true)
    private String evidenceImageUrl;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ImportSlipDetail (N) -> (1) ImportSlip
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "import_slip_id", nullable = false)
    private ImportSlip importSlip;

    // ImportSlipDetail (N) -> (1) Product
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
}