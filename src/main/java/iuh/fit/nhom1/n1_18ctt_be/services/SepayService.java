package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;

import java.math.BigDecimal;

public interface SepayService {
    String generateQrUrl(Long orderId, BigDecimal orderAmount);

    boolean processWebhook(BigDecimal transferAmount, String content, String description);

    OrderStatus getOrderStatus(Long orderId);

    boolean expireOrder(Long orderId);
}

