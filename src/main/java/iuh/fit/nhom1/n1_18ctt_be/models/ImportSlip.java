package iuh.fit.nhom1.n1_18ctt_be.models;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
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
@Table(name = "import_slips")
public class ImportSlip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long importSlipId;

    private LocalDateTime importDate;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SlipStatus status;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ImportSlip (N) -> (1) User (Admin)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_user_id", nullable = false)
    private User admin;

    // ImportSlip (N) -> (1) Supplier
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    // ImportSlip (1) -> (N) ImportSlipDetail
    @OneToMany(mappedBy = "importSlip", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ImportSlipDetail> importSlipDetails;
}