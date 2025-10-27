package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.ChatRequest;
import iuh.fit.nhom1.n1_18ctt_be.dtos.ChatResponse;
import iuh.fit.nhom1.n1_18ctt_be.models.ChatMessage;
import iuh.fit.nhom1.n1_18ctt_be.services.AIRecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ChatAIController {

    private final AIRecommendationService aiRecommendationService;

    /**
     * Send message to AI and get recommendation
     * POST /api/chat/send
     */
    @PostMapping("/send")
    public ResponseEntity<ChatResponse> sendMessage(@RequestBody ChatRequest request) {
        try {
            log.info("Received chat request: {}", request.getMessage());
            
            if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                    ChatResponse.builder()
                        .message("Tin nhắn không được để trống")
                        .build()
                );
            }

            ChatResponse response = aiRecommendationService.processChat(request);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error processing chat request: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ChatResponse.builder()
                    .message("Đã có lỗi xảy ra khi xử lý yêu cầu của bạn: " + e.getMessage())
                    .build()
            );
        }
    }

    /**
     * Get chat history for a session
     * GET /api/chat/history/{sessionId}
     */
    @GetMapping("/history/{sessionId}")
    public ResponseEntity<List<ChatMessage>> getChatHistory(@PathVariable String sessionId) {
        try {
            List<ChatMessage> history = aiRecommendationService.getChatHistory(sessionId);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            log.error("Error getting chat history: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Clear chat history for a session
     * DELETE /api/chat/history/{sessionId}
     */
    @DeleteMapping("/history/{sessionId}")
    public ResponseEntity<Void> clearChatHistory(@PathVariable String sessionId) {
        try {
            aiRecommendationService.clearChatHistory(sessionId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("Error clearing chat history: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Health check endpoint
     * GET /api/chat/health
     */
    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Chat AI Service is running");
    }
}

