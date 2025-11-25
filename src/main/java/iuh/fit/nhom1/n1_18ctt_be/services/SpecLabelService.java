package iuh.fit.nhom1.n1_18ctt_be.services;

import java.util.Map;

public interface SpecLabelService {
    /**
     * Lấy tất cả spec labels (từ file + database)
     * @return Map với key là spec key, value là label tiếng Việt
     */
    Map<String, String> getAllSpecLabels();
    
    /**
     * Cập nhật spec-labels.json với các spec keys mới từ database
     * Tự động thêm các keys mới chưa có trong file
     */
    void updateSpecLabelsFromDatabase();
    
    /**
     * Lấy label cho một spec key cụ thể
     * @param key Spec key
     * @return Label tiếng Việt hoặc key nếu không tìm thấy
     */
    String getLabel(String key);
}
