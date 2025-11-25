package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.dtos.PriceHistoryDTO;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ProductPriceService {
    /**
     * Lấy giá hiện tại của sản phẩm
     */
    Optional<ProductPrice> getCurrentPrice(Product product);
    
    /**
     * Lấy giá hiện tại của sản phẩm theo ID
     */
    Optional<BigDecimal> getCurrentPriceByProductId(Long productId);
    
    /**
     * Lấy toàn bộ lịch sử giá của sản phẩm
     */
    List<PriceHistoryDTO> getPriceHistory(Product product);
    
    /**
     * Lấy lịch sử giá của sản phẩm theo ID
     */
    List<PriceHistoryDTO> getPriceHistoryByProductId(Long productId);
    
    /**
     * Lấy lịch sử giá trong khoảng thời gian
     */
    List<PriceHistoryDTO> getPriceHistoryByDateRange(Product product, LocalDateTime startDate, LocalDateTime endDate);
    
    /**
     * Lấy giá tại một thời điểm cụ thể
     */
    Optional<BigDecimal> getPriceAtDateTime(Product product, LocalDateTime dateTime);
    
    /**
     * Cập nhật giá sản phẩm (tự động đóng giá cũ và tạo giá mới)
     * 
     * QUAN TRỌNG: Method này KHÔNG XÓA giá cũ, chỉ đóng giá cũ (set endDate) và tạo giá mới.
     * Tất cả lịch sử giá được giữ lại trong database để theo dõi biến động giá theo thời gian.
     * 
     * LƯU Ý: KHÔNG BAO GIỜ xóa ProductPrice trực tiếp trong code business logic.
     * Chỉ có thể xóa trong DataInitializer khi khởi tạo dữ liệu mẫu.
     */
    ProductPrice updateProductPrice(Product product, BigDecimal newPrice);
    
    /**
     * Thống kê biến động giá
     */
    Map<String, Object> getPriceStatistics(Product product);
    
    /**
     * Tính phần trăm thay đổi giá
     */
    BigDecimal calculatePriceChangePercent(BigDecimal oldPrice, BigDecimal newPrice);
}
