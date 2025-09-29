package iuh.fit.nhom1.n1_18ctt_be.models;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.ConfigStatus;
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
@Table(name = "hot_pc_configs")
public class HotPCConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long configId;

    @Column(nullable = false, length = 150)
    private String configName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 150)
    private String url;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ConfigStatus status;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // HotPCConfig (1) -> (N) HotPCConfigDetail
    @OneToMany(mappedBy = "hotPCConfig", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HotPCConfigDetail> configDetails;
}