package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.dtos.PriceHistoryDTO;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductPriceRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.ProductPriceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ProductPriceServiceImpl implements ProductPriceService {

    private final ProductPriceRepository productPriceRepository;
    private final ProductRepository productRepository;

    @Override
    public Optional<ProductPrice> getCurrentPrice(Product product) {
        return productPriceRepository.findFirstByProductAndEndDateIsNullOrderByStartDateDesc(product);
    }

    @Override
    public Optional<BigDecimal> getCurrentPriceByProductId(Long productId) {
        return productRepository.findById(productId)
                .flatMap(this::getCurrentPrice)
                .map(ProductPrice::getPrice);
    }

    @Override
    public List<PriceHistoryDTO> getPriceHistory(Product product) {
        List<ProductPrice> prices = productPriceRepository.findByProductOrderByStartDateDesc(product);
        return convertToDTOs(prices, product);
    }

    @Override
    public List<PriceHistoryDTO> getPriceHistoryByProductId(Long productId) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            return Collections.emptyList();
        }
        return getPriceHistory(productOpt.get());
    }

    @Override
    public List<PriceHistoryDTO> getPriceHistoryByDateRange(Product product, LocalDateTime startDate, LocalDateTime endDate) {
        List<ProductPrice> prices = productPriceRepository.findByProductAndDateRange(product, startDate, endDate);
        return convertToDTOs(prices, product);
    }

    @Override
    public Optional<BigDecimal> getPriceAtDateTime(Product product, LocalDateTime dateTime) {
        return productPriceRepository.findPriceAtDateTime(product, dateTime)
                .map(ProductPrice::getPrice);
    }

    /**
     * Cập nhật giá sản phẩm.
     * 
     * QUAN TRỌNG: Method này KHÔNG XÓA giá cũ, chỉ đóng giá cũ (set endDate) và tạo giá mới.
     * Tất cả lịch sử giá được giữ lại trong database để theo dõi biến động giá theo thời gian.
     * 
     * Logic:
     * 1. Kiểm tra giá mới có hợp lệ không (không null, > 0)
     * 2. Lấy giá hiện tại của sản phẩm (endDate = null)
     * 3. Nếu giá thay đổi:
     *    - Đóng giá cũ bằng cách set endDate = thời gian hiện tại
     *    - Tạo record giá mới với startDate = thời gian hiện tại, endDate = null
     * 4. Nếu giá không thay đổi, trả về giá hiện tại
     * 
     * @param product Sản phẩm cần cập nhật giá
     * @param newPrice Giá mới
     * @return ProductPrice record mới được tạo (hoặc giá hiện tại nếu không thay đổi)
     * @throws IllegalArgumentException nếu giá mới không hợp lệ
     */
    @Override
    @Transactional
    public ProductPrice updateProductPrice(Product product, BigDecimal newPrice) {
        log.debug("Bắt đầu cập nhật giá cho sản phẩm ID: {}, tên: {}, giá mới: {}", 
                  product.getProductId(), product.getProductName(), newPrice);
        
        // Validation: Kiểm tra newPrice không null và > 0
        if (newPrice == null) {
            log.error("Giá sản phẩm không được để trống cho sản phẩm ID: {}", product.getProductId());
            throw new IllegalArgumentException("Giá sản phẩm không được để trống");
        }
        if (newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("Giá sản phẩm phải lớn hơn 0. Giá nhập vào: {} cho sản phẩm ID: {}", 
                      newPrice, product.getProductId());
            throw new IllegalArgumentException("Giá sản phẩm phải lớn hơn 0");
        }

        // Lấy giá hiện tại (endDate = null)
        Optional<ProductPrice> currentPriceOpt = getCurrentPrice(product);
        
        // Kiểm tra xem giá có thay đổi không
        boolean priceChanged = currentPriceOpt.isEmpty() || 
                               currentPriceOpt.get().getPrice().compareTo(newPrice) != 0;

        // Nếu giá thay đổi, đóng giá cũ và tạo giá mới
        if (priceChanged) {
            // Đóng giá cũ nếu có - KHÔNG XÓA, chỉ set endDate
            currentPriceOpt.ifPresent(oldPrice -> {
                LocalDateTime now = LocalDateTime.now();
                log.info("Đóng giá cũ cho sản phẩm ID: {}. Giá cũ: {}, Price ID: {}, EndDate: {}", 
                         product.getProductId(), oldPrice.getPrice(), oldPrice.getPriceId(), now);
                oldPrice.setEndDate(now);
                productPriceRepository.save(oldPrice);
                log.debug("Đã đóng giá cũ thành công. Price ID: {}", oldPrice.getPriceId());
            });

            // Tạo giá mới - KHÔNG XÓA giá cũ, chỉ tạo record mới
            LocalDateTime now = LocalDateTime.now();
            ProductPrice newPriceRecord = ProductPrice.builder()
                    .product(product)
                    .price(newPrice)
                    .startDate(now)
                    .endDate(null) // Giá mới chưa có endDate (đang áp dụng)
                    .build();
            
            ProductPrice savedPrice = productPriceRepository.save(newPriceRecord);
            log.info("Đã tạo giá mới cho sản phẩm ID: {}. Giá mới: {}, Price ID: {}, StartDate: {}", 
                     product.getProductId(), newPrice, savedPrice.getPriceId(), now);
            log.debug("Hoàn thành cập nhật giá. Lịch sử giá được giữ nguyên trong database.");
            
            return savedPrice;
        }

        // Nếu giá không thay đổi, trả về giá hiện tại
        log.debug("Giá không thay đổi cho sản phẩm ID: {}. Giá hiện tại: {}", 
                  product.getProductId(), currentPriceOpt.get().getPrice());
        return currentPriceOpt.get();
    }

    @Override
    public Map<String, Object> getPriceStatistics(Product product) {
        Map<String, Object> stats = new HashMap<>();
        
        List<ProductPrice> prices = productPriceRepository.findByProductOrderByStartDateDesc(product);
        
        if (prices.isEmpty()) {
            return stats;
        }

        // Giá hiện tại
        Optional<ProductPrice> currentPrice = getCurrentPrice(product);
        currentPrice.ifPresent(price -> stats.put("currentPrice", price.getPrice()));

        // Giá đầu tiên
        Optional<ProductPrice> firstPrice = productPriceRepository.findFirstByProductOrderByStartDateAsc(product);
        firstPrice.ifPresent(price -> stats.put("firstPrice", price.getPrice()));

        // Giá cao nhất
        Optional<ProductPrice> highestPrice = productPriceRepository.findFirstByProductOrderByPriceDesc(product);
        highestPrice.ifPresent(price -> stats.put("highestPrice", price.getPrice()));

        // Giá thấp nhất
        Optional<ProductPrice> lowestPrice = productPriceRepository.findFirstByProductOrderByPriceAsc(product);
        lowestPrice.ifPresent(price -> stats.put("lowestPrice", price.getPrice()));

        // Số lần thay đổi giá (số record - 1, vì record đầu tiên không phải là thay đổi)
        long totalRecords = productPriceRepository.countByProduct(product);
        long changeCount = Math.max(0, totalRecords - 1);
        stats.put("changeCount", changeCount);

        // Tính phần trăm thay đổi từ giá đầu đến giá hiện tại
        if (firstPrice.isPresent() && currentPrice.isPresent()) {
            BigDecimal first = firstPrice.get().getPrice();
            BigDecimal current = currentPrice.get().getPrice();
            BigDecimal changePercent = calculatePriceChangePercent(first, current);
            stats.put("totalChangePercent", changePercent);
            stats.put("totalChangeAmount", current.subtract(first));
        }

        return stats;
    }

    @Override
    public BigDecimal calculatePriceChangePercent(BigDecimal oldPrice, BigDecimal newPrice) {
        if (oldPrice == null || newPrice == null || oldPrice.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal change = newPrice.subtract(oldPrice);
        return change.divide(oldPrice, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    /**
     * Chuyển đổi danh sách ProductPrice sang PriceHistoryDTO
     */
    private List<PriceHistoryDTO> convertToDTOs(List<ProductPrice> prices, Product product) {
        if (prices.isEmpty()) {
            return Collections.emptyList();
        }

        List<PriceHistoryDTO> dtos = new ArrayList<>();
        ProductPrice previousPrice = null;

        for (int i = 0; i < prices.size(); i++) {
            ProductPrice currentPrice = prices.get(i);
            PriceHistoryDTO dto = PriceHistoryDTO.builder()
                    .priceId(currentPrice.getPriceId())
                    .price(currentPrice.getPrice())
                    .startDate(currentPrice.getStartDate())
                    .endDate(currentPrice.getEndDate())
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .sku(product.getSku())
                    .duration(calculateDuration(currentPrice.getStartDate(), currentPrice.getEndDate()))
                    .build();

            // Tính thay đổi giá so với giá trước đó
            if (previousPrice != null) {
                BigDecimal priceChange = currentPrice.getPrice().subtract(previousPrice.getPrice());
                BigDecimal priceChangePercent = calculatePriceChangePercent(previousPrice.getPrice(), currentPrice.getPrice());
                dto.setPriceChange(priceChange);
                dto.setPriceChangePercent(priceChangePercent);
            } else {
                dto.setPriceChange(BigDecimal.ZERO);
                dto.setPriceChangePercent(BigDecimal.ZERO);
            }

            dtos.add(dto);
            previousPrice = currentPrice;
        }

        return dtos;
    }

    /**
     * Tính thời gian áp dụng giá
     */
    private String calculateDuration(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null) {
            return "N/A";
        }

        LocalDateTime end = (endDate != null) ? endDate : LocalDateTime.now();
        Duration duration = Duration.between(startDate, end);

        long days = duration.toDays();
        long hours = duration.toHours() % 24;
        long minutes = duration.toMinutes() % 60;

        if (days > 0) {
            return String.format("%d ngày %d giờ", days, hours);
        } else if (hours > 0) {
            return String.format("%d giờ %d phút", hours, minutes);
        } else {
            return String.format("%d phút", minutes);
        }
    }
}
