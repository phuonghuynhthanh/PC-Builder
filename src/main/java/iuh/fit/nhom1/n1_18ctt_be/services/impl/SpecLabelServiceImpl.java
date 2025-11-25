package iuh.fit.nhom1.n1_18ctt_be.services.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.repository.ProductRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.SpecLabelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SpecLabelServiceImpl implements SpecLabelService {

    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String SPEC_LABELS_FILE = "static/js/spec-labels.json";

    @Override
    public Map<String, String> getAllSpecLabels() {
        Map<String, String> labels = new HashMap<>();
        
        // Đọc labels từ file tĩnh
        try {
            ClassPathResource resource = new ClassPathResource(SPEC_LABELS_FILE);
            if (resource.exists()) {
                Map<String, String> fileLabels = objectMapper.readValue(
                    resource.getInputStream(), 
                    objectMapper.getTypeFactory().constructMapType(Map.class, String.class, String.class)
                );
                labels.putAll(fileLabels);
            }
        } catch (Exception e) {
            log.warn("Không thể đọc spec-labels.json từ classpath: {}", e.getMessage());
        }
        
        // Quét tất cả products để tìm spec keys mới
        List<Product> products = productRepository.findAll();
        Set<String> allSpecKeys = new HashSet<>();
        
        for (Product product : products) {
            if (product.getSpecsJson() != null && !product.getSpecsJson().trim().isEmpty()) {
                try {
                    Map<String, Object> specs = objectMapper.readValue(
                        product.getSpecsJson(),
                        objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class)
                    );
                    allSpecKeys.addAll(specs.keySet());
                } catch (Exception e) {
                    log.warn("Không thể parse specsJson cho product {}: {}", product.getProductId(), e.getMessage());
                }
            }
        }
        
        // Thêm các keys mới chưa có label (sử dụng key làm label mặc định)
        for (String key : allSpecKeys) {
            if (!labels.containsKey(key)) {
                labels.put(key, formatKeyAsLabel(key));
            }
        }
        
        return labels;
    }

    @Override
    public void updateSpecLabelsFromDatabase() {
        try {
            Map<String, String> currentLabels = new HashMap<>();
            
            // Đọc labels hiện có từ file
            ClassPathResource resource = new ClassPathResource(SPEC_LABELS_FILE);
            if (resource.exists()) {
                try {
                    Map<String, String> fileLabels = objectMapper.readValue(
                        resource.getInputStream(),
                        objectMapper.getTypeFactory().constructMapType(Map.class, String.class, String.class)
                    );
                    currentLabels.putAll(fileLabels);
                } catch (Exception e) {
                    log.warn("Không thể đọc file hiện có: {}", e.getMessage());
                }
            }
            
            // Quét tất cả products để tìm spec keys
            List<Product> products = productRepository.findAll();
            Set<String> allSpecKeys = new HashSet<>();
            
            for (Product product : products) {
                if (product.getSpecsJson() != null && !product.getSpecsJson().trim().isEmpty()) {
                    try {
                        Map<String, Object> specs = objectMapper.readValue(
                            product.getSpecsJson(),
                            objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class)
                        );
                        allSpecKeys.addAll(specs.keySet());
                    } catch (Exception e) {
                        log.warn("Không thể parse specsJson cho product {}: {}", product.getProductId(), e.getMessage());
                    }
                }
            }
            
            // Thêm các keys mới chưa có trong file
            boolean hasNewKeys = false;
            for (String key : allSpecKeys) {
                if (!currentLabels.containsKey(key)) {
                    currentLabels.put(key, formatKeyAsLabel(key));
                    hasNewKeys = true;
                }
            }
            
            // Ghi lại file nếu có keys mới
            if (hasNewKeys || !resource.exists()) {
                try {
                    // Thử tìm file trong project root (development mode)
                    Path filePath = null;
                    
                    // Thử các đường dẫn có thể có
                    String[] possiblePaths = {
                        "src/main/resources/" + SPEC_LABELS_FILE,
                        System.getProperty("user.dir") + "/src/main/resources/" + SPEC_LABELS_FILE
                    };
                    
                    for (String pathStr : possiblePaths) {
                        Path testPath = Paths.get(pathStr);
                        if (Files.exists(testPath.getParent()) || testPath.getParent().toFile().mkdirs()) {
                            filePath = testPath;
                            break;
                        }
                    }
                    
                    // Nếu không tìm thấy, tạo từ đường dẫn hiện tại
                    if (filePath == null) {
                        filePath = Paths.get("src/main/resources/" + SPEC_LABELS_FILE);
                    }
                    
                    // Tạo thư mục nếu chưa có
                    Files.createDirectories(filePath.getParent());
                    
                    // Ghi file với format đẹp
                    try (FileWriter writer = new FileWriter(filePath.toFile())) {
                        objectMapper.writerWithDefaultPrettyPrinter().writeValue(writer, currentLabels);
                        log.info("Đã cập nhật spec-labels.json tại {} với {} keys", filePath, currentLabels.size());
                    }
                } catch (Exception fileWriteException) {
                    log.warn("Không thể ghi file spec-labels.json (có thể đang chạy trong JAR). " +
                            "File sẽ được cập nhật tự động khi chạy lại trong development mode. " +
                            "Lỗi: {}", fileWriteException.getMessage());
                    // Trong trường hợp chạy trong JAR, không thể ghi file nhưng không ảnh hưởng đến chức năng
                    // getAllSpecLabels() vẫn sẽ trả về labels từ database
                }
            }
            
        } catch (Exception e) {
            log.error("Lỗi khi cập nhật spec-labels.json: {}", e.getMessage(), e);
        }
    }

    @Override
    public String getLabel(String key) {
        Map<String, String> allLabels = getAllSpecLabels();
        return allLabels.getOrDefault(key, formatKeyAsLabel(key));
    }
    
    /**
     * Format key thành label tiếng Việt mặc định
     * Ví dụ: "coreCount" -> "Core Count", "readSpeed" -> "Read Speed"
     */
    private String formatKeyAsLabel(String key) {
        if (key == null || key.isEmpty()) {
            return key;
        }
        
        // Chuyển camelCase thành Title Case
        String formatted = key.replaceAll("([a-z])([A-Z])", "$1 $2");
        // Capitalize first letter
        formatted = formatted.substring(0, 1).toUpperCase() + formatted.substring(1);
        
        return formatted;
    }
}
