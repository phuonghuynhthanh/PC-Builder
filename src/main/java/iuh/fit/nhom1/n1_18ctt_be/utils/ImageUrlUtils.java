package iuh.fit.nhom1.n1_18ctt_be.utils;

/**
 * Utility class để xử lý image URLs
 * Hỗ trợ Cloudinary và các direct image URLs
 */
public class ImageUrlUtils {

    /**
     * Chuyển đổi image URL sang format có thể hiển thị trực tiếp
     * Cloudinary URLs đã có thể dùng trực tiếp với thẻ img
     * 
     * @param url URL gốc
     * @return URL đã được xử lý (hoặc URL gốc nếu đã hợp lệ)
     */
    public static String convertToDirectImageUrl(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }

        // Cloudinary URLs và các direct image URLs đã có thể dùng trực tiếp
        return url;
    }

    /**
     * Kiểm tra xem URL có phải là Cloudinary URL không
     * 
     * @param url URL cần kiểm tra
     * @return true nếu là Cloudinary URL, false nếu không
     */
    public static boolean isCloudinaryUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        return url.contains("cloudinary.com");
    }
}

