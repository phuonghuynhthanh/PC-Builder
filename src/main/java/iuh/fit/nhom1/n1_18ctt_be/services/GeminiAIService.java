package iuh.fit.nhom1.n1_18ctt_be.services;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class GeminiAIService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.model}")
    private String model;

    private final OkHttpClient httpClient;
    private final Gson gson;

    public GeminiAIService() {
        this.httpClient = new OkHttpClient.Builder()
            // Đã tối ưu timeout (60s) cho các yêu cầu phức tạp
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS) 
            .build();
        this.gson = new Gson();
    }

    public String generateContent(String prompt, List<String> conversationHistory) throws IOException {
    final int MAX_RETRIES = 5;
    long initialDelayMs = 1000; // Độ trễ ban đầu: 1 giây
    long delayMs = initialDelayMs;

    for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
        try {
            // SỬA LỖI 404: Dùng lại v1beta API để đảm bảo tương thích tên mô hình
            String apiUrl = String.format(
                "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent",
                model
            );
            JsonObject requestBody = buildRequestBody(prompt, conversationHistory);

            Request request = new Request.Builder()
                .url(apiUrl + "?key=" + apiKey)
                .post(RequestBody.create(
                    requestBody.toString(),
                    MediaType.parse("application/json")
                ))
                .build();

            // THỰC HIỆN GỌI API
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                    
                    // BẮT LỖI 503 VÀ THỬ LẠI
                    if (response.code() == 503 && attempt < MAX_RETRIES) {
                        log.warn("Gemini API 503 detected. Retrying in {}ms (Attempt {}/{})", delayMs, attempt, MAX_RETRIES);
                        
                        // Chờ đợi
                        try {
                            Thread.sleep(delayMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new IOException("Retry process interrupted", ie);
                        }
                        
                        // Tăng độ trễ theo lũy thừa cho lần thử tiếp theo (1s, 2s, 4s, 8s,...)
                        delayMs *= 2; 
                        continue; // Tiếp tục vòng lặp for (thử lại)
                    }
                    
                    // Ném lỗi nếu không phải 503, hoặc đã hết số lần thử lại
                    log.error("Gemini API error: {} - {}", response.code(), errorBody);
                    throw new IOException("Gemini API error: " + response.code() + " - " + errorBody);
                }

                String responseBody = response.body().string();
                return extractTextFromResponse(responseBody); // Trả về nếu thành công
            }

        } catch (IOException e) {
            // Nếu có lỗi mạng hoặc lỗi API khác (ví dụ: Timeout)
            if (attempt < MAX_RETRIES) {
                 log.error("Network or API error, retrying in {}ms (Attempt {}/{}): {}", delayMs, attempt, MAX_RETRIES, e.getMessage());
                 try {
                     Thread.sleep(delayMs);
                 } catch (InterruptedException ie) {
                     Thread.currentThread().interrupt();
                     throw new IOException("Retry process interrupted", ie);
                 }
                 delayMs *= 2;
                 continue;
            }
            throw e; // Ném lỗi cuối cùng nếu đã hết số lần thử
        }
    }
    
    // Nếu vượt qua vòng lặp (chỉ xảy ra khi MAX_RETRIES = 0, nhưng ta dùng MAX_RETRIES = 5)
    throw new IOException("Gemini API failed after " + MAX_RETRIES + " retries.");
}
        
    
    private JsonObject buildRequestBody(String prompt, List<String> conversationHistory) {
        JsonObject requestBody = new JsonObject();
        JsonArray contents = new JsonArray();

        if (conversationHistory != null && !conversationHistory.isEmpty()) {
            for (int i = 0; i < conversationHistory.size(); i++) {
                JsonObject message = new JsonObject();
                JsonArray parts = new JsonArray();
                JsonObject part = new JsonObject();
                part.addProperty("text", conversationHistory.get(i));
                parts.add(part);
                message.add("parts", parts);
                message.addProperty("role", i % 2 == 0 ? "user" : "model");
                contents.add(message);
            }
        }

        JsonObject currentMessage = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);
        parts.add(part);
        currentMessage.add("parts", parts);
        currentMessage.addProperty("role", "user");
        contents.add(currentMessage);

        requestBody.add("contents", contents);

        JsonObject generationConfig = new JsonObject();
        generationConfig.addProperty("temperature", 0.7);
        generationConfig.addProperty("topK", 40);
        generationConfig.addProperty("topP", 0.95);
        generationConfig.addProperty("maxOutputTokens", 2048);
        requestBody.add("generationConfig", generationConfig);

        return requestBody;
    }

    private String extractTextFromResponse(String responseBody) {
        try {
            JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
            
            if (jsonResponse.has("candidates")) {
                JsonArray candidates = jsonResponse.getAsJsonArray("candidates");
                if (candidates.size() > 0) {
                    JsonObject candidate = candidates.get(0).getAsJsonObject();
                    if (candidate.has("content")) {
                        JsonObject content = candidate.getAsJsonObject("content");
                        if (content.has("parts")) {
                            JsonArray partArray = content.getAsJsonArray("parts");
                            if (partArray.size() > 0) {
                                JsonObject firstPart = partArray.get(0).getAsJsonObject();
                                if (firstPart.has("text")) {
                                    return firstPart.get("text").getAsString();
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error parsing Gemini response: ", e);
        }
        
        return "Xin lỗi, tôi không thể tạo phản hồi lúc này.";
    }
}

