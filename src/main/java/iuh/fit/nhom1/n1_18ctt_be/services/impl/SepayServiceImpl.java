package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import iuh.fit.nhom1.n1_18ctt_be.config.SepayConfig;
import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.SepayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Slf4j
public class SepayServiceImpl implements SepayService {

    private final SepayConfig sepayConfig;
    private final OrderRepository orderRepository;

    @Override
    public String generateQrUrl(Long orderId, BigDecimal orderAmount) {
        BigDecimal amount = orderAmount;

        String baseUrl = "https://qr.sepay.vn/img";
        String account = sepayConfig.getAccount();
        String bank = sepayConfig.getBank();
        String amountStr = amount.toString();
        String des = "-" + orderId + "-CHUYEN TIEN";

        String qrUrl = String.format("%s?acc=%s&bank=%s&amount=%s&des=%s",
                baseUrl,
                URLEncoder.encode(account, StandardCharsets.UTF_8),
                URLEncoder.encode(bank, StandardCharsets.UTF_8),
                URLEncoder.encode(amountStr, StandardCharsets.UTF_8),
                URLEncoder.encode(des, StandardCharsets.UTF_8));

        log.info("Generated Sepay QR URL for order {}: {}", orderId, qrUrl);
        return qrUrl;
    }

    @Override
    @Transactional
    public boolean processWebhook(BigDecimal transferAmount, String content, String description) {
        try {
            log.info("Processing webhook - Amount: {}, Content: {}, Description: {}",
                    transferAmount, content, description);

            Long orderId = extractOrderIdFromContent(content, description);
            if (orderId == null) {
                log.warn("Could not extract order ID from content: '{}' or description: '{}'", content, description);
                return false;
            }

            log.info("Extracted orderId: {}", orderId);

            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

            log.info("Found order {} with status: {}, totalPrice: {}, orderType: {}",
                    orderId, order.getStatus(), order.getTotalPrice(), order.getOrderType());

            if (order.getOrderType() != iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType.ONLINE) {
                log.warn("Order {} is not ONLINE type, ignoring webhook", orderId);
                return false;
            }

            BigDecimal expectedAmount = sepayConfig.isDemoMode()
                    ? sepayConfig.getDemoAmount()
                    : order.getTotalPrice();

            log.info("Expected amount: {} (demoMode: {}), Received: {}",
                    expectedAmount, sepayConfig.isDemoMode(), transferAmount);

            if (transferAmount.compareTo(expectedAmount) != 0) {
                log.warn("Webhook amount mismatch for order {}. Expected: {}, Received: {}",
                        orderId, expectedAmount, transferAmount);
                return false;
            }

            if (order.getStatus() == OrderStatus.PAID ||
                    order.getStatus() == OrderStatus.COMPLETED) {
                log.info("Order {} already paid or completed", orderId);
                return true;
            }

            order.setStatus(OrderStatus.PAID);
            orderRepository.save(order);

            log.info("Order {} marked as PAID via Sepay webhook. Amount: {}, Content: {}, Description: {}",
                    orderId, transferAmount, content, description);
            return true;
        } catch (Exception e) {
            log.error("Error processing Sepay webhook. Content: {}, Description: {}, Amount: {}, Error: {}",
                    content, description, transferAmount, e.getMessage(), e);
            return false;
        }
    }

    private Long extractOrderIdFromContent(String content, String description) {
        String searchText = "";
        if (content != null && !content.trim().isEmpty()) {
            searchText += content + " ";
        }
        if (description != null && !description.trim().isEmpty()) {
            searchText += description;
        }

        if (searchText.trim().isEmpty()) {
            log.warn("Both content and description are empty");
            return null;
        }

        log.info("Searching for orderId in text: {}", searchText);

        java.util.regex.Pattern[] patterns = {
                java.util.regex.Pattern.compile("-(\\d+)-"), // -23-
                java.util.regex.Pattern.compile("-(\\d+)(?![\\d-])"), // -23 (không có số hoặc - sau)
                java.util.regex.Pattern.compile("(\\d+)-(?![\\d])"), // 23- (không có số sau)
                java.util.regex.Pattern.compile("\\b(\\d{1,6})\\b") // số có 1-6 chữ số (word boundary)
        };

        for (int i = 0; i < patterns.length; i++) {
            java.util.regex.Matcher matcher = patterns[i].matcher(searchText);
            while (matcher.find()) {
                try {
                    String numberStr = matcher.group(1);
                    Long orderId = Long.parseLong(numberStr);
                    log.info("Found potential orderId from pattern {}: {}", i + 1, orderId);

                    if (orderRepository.existsById(orderId)) {
                        Order order = orderRepository.findById(orderId).orElse(null);
                        if (order != null
                                && order.getOrderType() == iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType.ONLINE) {
                            log.info("Confirmed orderId {} exists and is ONLINE type", orderId);
                            return orderId;
                        } else {
                            log.debug("OrderId {} exists but is not ONLINE type", orderId);
                        }
                    } else {
                        log.debug("OrderId {} does not exist in database", orderId);
                    }
                } catch (NumberFormatException e) {
                    log.debug("Failed to parse orderId: {}", matcher.group(1));
                }
            }
        }

        log.warn("Could not find any valid orderId in text: {}", searchText);
        return null;
    }

    @Override
    public OrderStatus getOrderStatus(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        return order.getStatus();
    }

    @Override
    @Transactional
    public boolean expireOrder(Long orderId) {
        try {
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));

            if (order.getStatus() == OrderStatus.PAID ||
                    order.getStatus() == OrderStatus.COMPLETED ||
                    order.getStatus() == OrderStatus.EXPIRED ||
                    order.getStatus() == OrderStatus.CANCELLED) {
                log.info("Order {} cannot be expired. Current status: {}", orderId, order.getStatus());
                return false;
            }

            if (order.getOrderType() != iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType.ONLINE) {
                log.warn("Order {} is not ONLINE type, cannot expire", orderId);
                return false;
            }

            order.setStatus(OrderStatus.EXPIRED);
            orderRepository.save(order);

            log.info("Order {} expired due to payment timeout", orderId);
            return true;
        } catch (Exception e) {
            log.error("Error expiring order {}: {}", orderId, e.getMessage(), e);
            return false;
        }
    }
}

