package iuh.fit.nhom1.n1_18ctt_be.services;

import com.google.gson.Gson;
import iuh.fit.nhom1.n1_18ctt_be.dtos.ChatRequest;
import iuh.fit.nhom1.n1_18ctt_be.dtos.ChatResponse;
import iuh.fit.nhom1.n1_18ctt_be.dtos.ProductRecommendation;
import iuh.fit.nhom1.n1_18ctt_be.models.ChatMessage;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.ProductStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.ChatMessageRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIRecommendationService {

    // Giới hạn số lượng sản phẩm tối đa để đưa vào Prompt (RAG)
    private static final int MAX_PRODUCTS_IN_CONTEXT = 30;

    private final GeminiAIService geminiAIService;
    private final ProductRepository productRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final Gson gson;

    /**
     * Process chat message and return AI recommendation
     * - Nếu userId là null: Lưu session tạm thời (mất khi logout), dữ liệu lưu trong sessionStorage của browser
     * - Nếu userId != null: Lưu vào DB, dữ liệu persistent
     */
    @Transactional
    public ChatResponse processChat(ChatRequest request) {
        try {
            // Generate session ID if not provided
            String sessionId = request.getSessionId() != null ? 
                    request.getSessionId() : UUID.randomUUID().toString();

            // Save user message (chỉ lưu vào DB nếu đã login - userId != null)
            if (request.getUserId() != null) {
                saveUserMessage(request.getMessage(), sessionId, request.getUserId());
            } else {
                log.info("User not logged in - message not persisted to DB (stored in browser sessionStorage)");
            }

            // Get conversation history từ DB (nếu login) hoặc sessionStorage (nếu chưa login)
            List<String> conversationHistory = new ArrayList<>();
            if (request.getUserId() != null) {
                conversationHistory = getConversationHistory(sessionId);
            }

            // Create prompt with product context (RAG)
            String enhancedPrompt = createEnhancedPrompt(request.getMessage());

            // Get AI response
            String aiResponse = geminiAIService.generateContent(enhancedPrompt, conversationHistory);

            // Extract product recommendations from response
            List<ProductRecommendation> recommendations = extractRecommendations(aiResponse);

            // Save assistant message (chỉ lưu vào DB nếu đã login)
            if (request.getUserId() != null) {
                saveAssistantMessage(aiResponse, sessionId, request.getUserId(), recommendations);
            }

            // Build response
            return ChatResponse.builder()
                    .message(aiResponse)
                    .sessionId(sessionId)
                    .recommendations(recommendations)
                    .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME))
                    .build();

        } catch (IOException e) {
            log.error("Error processing chat: ", e);
            return ChatResponse.builder()
                    .message("Xin lỗi, đã có lỗi xảy ra. Vui lòng thử lại sau.")
                    .sessionId(request.getSessionId())
                    .recommendations(Collections.emptyList())
                    .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME))
                    .build();
        }
    }

    // ------------------- RAG (Retrieval-Augmented Generation) Logic -------------------

    /**
     * Create enhanced prompt with product context
     */
    private String createEnhancedPrompt(String userMessage) {
        String productContext = buildProductContext();
        
        return String.format("""
                Bạn là một chuyên gia tư vấn máy tính PC chuyên nghiệp và thân thiện.
                Nhiệm vụ của bạn là giúp khách hàng tìm kiếm linh kiện PC phù hợp dựa trên nhu cầu, ngân sách, và danh sách sản phẩm dưới đây.
                
                %%DANH SÁCH SẢN PHẨM TRONG KHO (CHỈ RECOMMEND CÁI NÀY):
                %s
                
                ==================== HƯỚNG DẪN QUAN TRỌNG ====================
                
                1️⃣ LUÔN TRA CỨU TÍNH NĂNG VÀ GIÁ:
                   - Xem yêu cầu của user (gaming, văn phòng, rendering, lập trình, etc.)
                   - So sánh với danh sách sản phẩm để tìm ra loại phù hợp
                   - Kiểm tra giá có nằm trong ngân sách không
                
                2️⃣ CẢM THẤY TỪ TỪ VÀ GIẢI THÍCH RÕ:
                   - Không chỉ nêu tên sản phẩm, phải giải thích TẠI SAO nó phù hợp
                   - Liên kết các linh kiện với nhau (VD: CPU + RAM + GPU cần tương thích)
                   - Đưa ra giá tiền cụ thể từ danh sách
                
                3️⃣ ĐỀ CẬP TÊN SẢN PHẨM CHÍNH XÁC:
                   ✅ Cách đúng: "Tôi đề xuất Intel Core i7-13700K"
                   ❌ Cách sai: "Tôi đề xuất một CPU i7"
                   ✅ Cách đúng: "Kingston Fury Beast 16GB DDR5"
                   ❌ Cách sai: "Một cái RAM Kingston"
                
                4️⃣ NẾU KHÔNG CÓ SẢN PHẨM PHỨC HỢP:
                   - Giải thích tại sao (VD: Ngân sách quá thấp, không có sản phẩm trong category)
                   - Đề xuất giải pháp thay thế hoặc tăng ngân sách
                   - Vẫn giữ thái độ thân thiện và chuyên nghiệp
                
                5️⃣ KHI RECOMMEND:
                   - Đề cập SKU nếu user hỏi tìm sản phẩm cụ thể
                   - Liệt kê các lựa chọn nếu có nhiều sản phẩm phù hợp
                   - Cho biết tồn kho (còn hàng hay hết)
                
                ================= ỨNG DỤNG THỰC TẾ =================
                Ví dụ User hỏi: "Mình muốn build PC chơi game, budget 20 triệu"
                
                Cách bạn phải làm:
                1. Xem danh sách → Tìm CPU, GPU, RAM, SSD giá phù hợp và phù hợp chơi game
                2. Kiểm tra tương thích (Socket, DDR5 support, power consumption)
                3. Tính tổng giá từ danh sách sản phẩm
                4. TRẢ LỜI VD: "Dựa vào ngân sách 20 triệu, tôi đề xuất:
                   - CPU: Intel Core i7-13700K (5.5 triệu)
                   - GPU: RTX 4070 (8 triệu)
                   - RAM: Kingston Fury Beast 32GB DDR5 (3.5 triệu)
                   - SSD: Samsung 980 Pro 1TB (2 triệu)
                   Tổng: ~19 triệu, đủ chơi game 1440p"
                
                ==================== KỲ VỌNG TỪ BẠN ====================
                ✅ Trả lời chi tiết, có logic rõ ràng
                ✅ Luôn đề cập tên sản phẩm CHÍNH XÁC từ danh sách
                ✅ Giải thích tại sao lại chọn sản phẩm đó
                ✅ Thân thiện và dễ hiểu
                ✅ Nếu không có sản phẩm, nói rõ lý do
                
                ==================== CÂU HỎI CỦA KHÁCH HÀNG ====================
                %s
                """, productContext, userMessage);
    }

    /**
     * Build product context from available products
     * Format chi tiết để AI có đủ thông tin recommend chính xác
     */
    private String buildProductContext() {
        // Lấy tất cả sản phẩm đang ACTIVE
        List<Product> products = productRepository.findByStatus(ProductStatus.ACTIVE);
        
        if (products.isEmpty()) {
            return "Hiện chưa có sản phẩm nào trong kho.";
        }
        
        // GIỚI HẠN SỐ LƯỢNG: Giảm tải cho mô hình AI và tránh lỗi Token Overload.
        List<Product> limitedProducts = products.stream()
            .limit(MAX_PRODUCTS_IN_CONTEXT)
            .collect(Collectors.toList());
        
        StringBuilder context = new StringBuilder();
        context.append("DANH SÁCH CHI TIẾT CÁC SẢN PHẨM:\n");
        context.append("=====================================\n");
        
        for (Product product : limitedProducts) {
            Double currentPrice = getCurrentPrice(product);
            String priceDisplay = currentPrice > 0 ? String.format("%,.0f VNĐ", currentPrice) : "Liên hệ";
            
            context.append(String.format("Tên: %s\n", product.getProductName()));
            context.append(String.format("SKU: %s\n", product.getSku()));
            context.append(String.format("Danh mục: %s\n", product.getCategory().getCategoryName()));
            context.append(String.format("Giá: %s\n", priceDisplay));
            context.append(String.format("Tồn kho: %d sản phẩm\n", product.getStockQuantity()));
            
            // Thêm specs nếu có
            if (product.getDescription() != null && !product.getDescription().isEmpty()) {
                String desc = product.getDescription().length() > 150 ? 
                    product.getDescription().substring(0, 150) + "..." : 
                    product.getDescription();
                context.append(String.format("Mô tả: %s\n", desc));
            }
            
            // Thêm thông số kỹ thuật nếu có
            if (product.getSocket() != null) {
                context.append(String.format("Socket: %s\n", product.getSocket()));
            }
            if (product.getMemoryType() != null) {
                context.append(String.format("Loại RAM: %s\n", product.getMemoryType()));
            }
            if (product.getStorageInterface() != null) {
                context.append(String.format("Interface: %s\n", product.getStorageInterface()));
            }
            
            context.append("-------------------------------------\n");
        }
        
        return context.toString();
    }

    /**
     * Get current price of a product (SỬA: Lấy giá mới nhất theo thời gian tạo, không phải giá cao nhất)
     */
    private Double getCurrentPrice(Product product) {
        if (product.getPrices() != null && !product.getPrices().isEmpty()) {
            // Tìm giá mới nhất (giá có createdAt lớn nhất)
            return product.getPrices().stream()
                    .max(Comparator.comparing(ProductPrice::getCreatedAt))
                    .map(pp -> pp.getPrice().doubleValue())
                    .orElse(0.0);
        }
        return 0.0;
    }

    // ------------------- Recommendation Extraction and History -------------------

    /**
     * Extract product recommendations from AI response
     * - Tìm SKU cụ thể: "SKU: ABC123"
     * - Nếu không có SKU, tìm tên sản phẩm được đề cập trong response
     */
    private List<ProductRecommendation> extractRecommendations(String aiResponse) {
        List<ProductRecommendation> recommendations = new ArrayList<>();
        Set<Product> recommendedProducts = new HashSet<>();
        
        // 1. Tìm SKU cụ thể
        Pattern skuPattern = Pattern.compile("SKU[:\\s]*([A-Z0-9\\-]+)", Pattern.CASE_INSENSITIVE);
        Matcher skuMatcher = skuPattern.matcher(aiResponse);
        
        while (skuMatcher.find()) {
            String sku = skuMatcher.group(1).trim();
            productRepository.findBySku(sku).ifPresent(recommendedProducts::add);
        }
        
        // 2. Nếu không có SKU, tìm tên sản phẩm được đề cập
        if (recommendedProducts.isEmpty()) {
            List<Product> allProducts = productRepository.findByStatus(ProductStatus.ACTIVE);
            
            for (Product product : allProducts) {
                // Kiểm tra xem tên sản phẩm có xuất hiện trong response không
                if (aiResponse.toLowerCase().contains(product.getProductName().toLowerCase())) {
                    recommendedProducts.add(product);
                }
            }
        }
        
        // Build recommendation list
        for (Product product : recommendedProducts) {
            recommendations.add(buildProductRecommendation(product, "Được AI đề xuất"));
        }
        
        log.info("Extracted {} product recommendations from AI response", recommendations.size());
        return recommendations;
    }

    /**
     * Build ProductRecommendation DTO from Product entity
     */
    private ProductRecommendation buildProductRecommendation(Product product, String reason) {
        return ProductRecommendation.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .sku(product.getSku())
                .currentPrice(getCurrentPrice(product))
                .mainImageUrl(product.getMainImageUrl())
                .reason(reason)
                .stockQuantity(product.getStockQuantity())
                .categoryName(product.getCategory().getCategoryName())
                .build();
    }

    /**
     * Get conversation history
     */
    private List<String> getConversationHistory(String sessionId) {
        List<ChatMessage> messages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        // Tối ưu: Chỉ lấy Content để truyền cho Gemini (đảm bảo đúng định dạng)
        return messages.stream()
                .map(ChatMessage::getContent)
                .collect(Collectors.toList());
    }

    /**
     * Save user message
     */
    private void saveUserMessage(String message, String sessionId, Long userId) {
        User user = userId != null ? userRepository.findById(userId).orElse(null) : null;
        
        ChatMessage chatMessage = ChatMessage.builder()
                .sessionId(sessionId)
                .role("user")
                .content(message)
                .user(user)
                .build();
        
        chatMessageRepository.save(chatMessage);
    }

    /**
     * Save assistant message
     */
    private void saveAssistantMessage(String message, String sessionId, Long userId, 
                                     List<ProductRecommendation> recommendations) {
        User user = userId != null ? userRepository.findById(userId).orElse(null) : null;
        
        String recommendedProductIds = recommendations.isEmpty() ? null : 
                gson.toJson(recommendations.stream()
                        .map(ProductRecommendation::getProductId)
                        .collect(Collectors.toList()));
        
        ChatMessage chatMessage = ChatMessage.builder()
                .sessionId(sessionId)
                .role("assistant")
                .content(message)
                .user(user)
                .recommendedProductIds(recommendedProductIds)
                .build();
        
        chatMessageRepository.save(chatMessage);
    }

    /**
     * Get chat history for a session
     */
    public List<ChatMessage> getChatHistory(String sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    /**
     * Clear chat history for a session
     */
    @Transactional
    public void clearChatHistory(String sessionId) {
        chatMessageRepository.deleteBySessionId(sessionId);
    }
}

