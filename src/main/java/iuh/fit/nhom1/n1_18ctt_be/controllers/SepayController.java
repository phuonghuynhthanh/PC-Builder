package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.SepayQrRequest;
import iuh.fit.nhom1.n1_18ctt_be.dtos.SepayQrResponse;
import iuh.fit.nhom1.n1_18ctt_be.dtos.SepayStatusResponse;
import iuh.fit.nhom1.n1_18ctt_be.dtos.SepayWebhookRequest;
import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.SepayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sepay")
@RequiredArgsConstructor
@Slf4j
public class SepayController {

    private final SepayService sepayService;
    private final OrderRepository orderRepository;

    @PostMapping("/qr")
    public ResponseEntity<?> generateQr(@RequestBody SepayQrRequest request) {
        try {
            if (request.getOrderId() == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Order ID is required"));
            }

            Order order = orderRepository.findById(request.getOrderId())
                    .orElseThrow(() -> new IllegalArgumentException("Order not found"));

            if (order.getOrderType() != iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType.ONLINE) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Order is not an ONLINE payment order"));
            }

            String qrUrl = sepayService.generateQrUrl(order.getOrderId(), order.getTotalPrice());

            SepayQrResponse response = SepayQrResponse.builder()
                    .qrUrl(qrUrl)
                    .orderId(order.getOrderId())
                    .amount(order.getTotalPrice().toString())
                    .build();

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error generating QR for order {}: {}", request.getOrderId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to generate QR: " + e.getMessage()));
        }
    }

    @PostMapping("/webhook")
    public ResponseEntity<?> webhook(@RequestBody SepayWebhookRequest request) {
        try {
            log.info(
                    "Received Sepay webhook: id={}, transferAmount={}, content={}, description={}, gateway={}, transferType={}",
                    request.getId(), request.getTransferAmount(), request.getContent(),
                    request.getDescription(), request.getGateway(), request.getTransferType());

            if (request.getTransferAmount() == null) {
                log.warn("Webhook missing transferAmount");
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "error", "transferAmount is required"));
            }

            if (request.getContent() == null && request.getDescription() == null) {
                log.warn("Webhook missing both content and description");
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "error", "content or description is required"));
            }

            if (!"in".equalsIgnoreCase(request.getTransferType())) {
                log.info("Ignoring webhook with transferType: {}", request.getTransferType());
                return ResponseEntity.ok(Map.of("success", true, "message", "Webhook ignored - not incoming transfer"));
            }

            boolean success = sepayService.processWebhook(
                    request.getTransferAmount(),
                    request.getContent(),
                    request.getDescription());

            if (success) {
                return ResponseEntity.ok(Map.of("success", true, "message", "Webhook processed successfully"));
            } else {
                log.warn("Webhook processing failed for amount: {}, content: {}, description: {}",
                        request.getTransferAmount(), request.getContent(), request.getDescription());
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "error", "Failed to process webhook. Check logs for details."));
            }
        } catch (Exception e) {
            log.error("Error processing webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Internal server error: " + e.getMessage()));
        }
    }

    @GetMapping("/order/{orderId}/status")
    public ResponseEntity<?> getOrderStatus(@PathVariable Long orderId) {
        try {
            OrderStatus status = sepayService.getOrderStatus(orderId);

            SepayStatusResponse response = SepayStatusResponse.builder()
                    .orderId(orderId)
                    .status(status.name())
                    .isPaid(status == OrderStatus.PAID || status == OrderStatus.COMPLETED)
                    .build();

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Error getting order status for order {}: {}", orderId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get order status"));
        }
    }

    @PostMapping("/order/{orderId}/expire")
    public ResponseEntity<?> expireOrder(@PathVariable Long orderId) {
        try {
            boolean success = sepayService.expireOrder(orderId);

            if (success) {
                return ResponseEntity.ok(Map.of("success", true, "message", "Order expired successfully"));
            } else {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "error", "Failed to expire order"));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            log.error("Error expiring order {}: {}", orderId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Failed to expire order"));
        }
    }
}

