package iuh.fit.nhom1.n1_18ctt_be.models;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherStatus;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.VoucherType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "vouchers")
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long voucherId;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private VoucherType discountType;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal value;

    @Column(precision = 18, scale = 2)
    private BigDecimal minimumOrderValue;

    @Column(nullable = false)
    private int usageLimit;

    private int usageCount;

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private VoucherStatus status;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
    
    // Voucher (1) -> (N) Order
    @OneToMany(mappedBy = "voucher")
    private List<Order> orders;
}