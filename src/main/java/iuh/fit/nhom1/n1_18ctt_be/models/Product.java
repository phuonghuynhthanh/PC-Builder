package iuh.fit.nhom1.n1_18ctt_be.models;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long productId;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false, length = 255)
    private String productName;

    @Column(length = 150)
    private String description;

    @Column(length = 255)
    private String mainImageUrl;

    @Column(nullable = false)
    private int stockQuantity;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProductStatus status;

    @Column(length = 255)
    private String specsJson;


    @Column(length = 30)
    private String socket;
    
    @Column(length = 10)
    private String memoryType;
    
    @Column(length = 20)
    private String storageInterface;
    
    private Integer m2Slots;
    
    private Integer sataPorts;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // Product (N) -> (1) Category
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    // Product (1) -> (N) ProductPrice
    // Lưu ý: Không dùng cascade để tránh JPA tự động xóa ProductPrice khi save Product
    // ProductPrice được quản lý độc lập qua ProductPriceRepository và ProductPriceService
    @OneToMany(mappedBy = "product")
    private List<ProductPrice> prices;

    // Product (1) -> (N) ProductImage
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductImage> images;

    // Product (1) -> (N) OrderDetail (Association Class)
    @OneToMany(mappedBy = "product")
    private List<OrderDetail> orderDetails;

    // Product (1) -> (N) CartItem (Association Class)
    @OneToMany(mappedBy = "product")
    private List<CartItem> cartItems;

    // Product (1) -> (N) ImportSlipDetail (Association Class)
    @OneToMany(mappedBy = "product")
    private List<ImportSlipDetail> importSlipDetails;

    // Product (1) -> (N) HotPCConfigDetail (Association Class)
    @OneToMany(mappedBy = "product")
    private List<HotPCConfigDetail> hotPCConfigDetails;
}