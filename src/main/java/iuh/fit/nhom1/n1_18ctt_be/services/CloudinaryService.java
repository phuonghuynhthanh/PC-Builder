package iuh.fit.nhom1.n1_18ctt_be.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    @Autowired
    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    /**
     * Upload image to Cloudinary
     * @param file MultipartFile to upload
     * @return URL of uploaded image
     */
    public String uploadImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be null or empty");
        }

        Map<String, Object> params = ObjectUtils.asMap(
            "resource_type", "image",
            "quality", "auto",
            "fetch_format", "auto"
        );

        Map<?, ?> uploadResult = cloudinary.uploader().upload(file.getBytes(), params);
        return (String) uploadResult.get("secure_url");
    }

    /**
     * Delete image from Cloudinary
     * @param publicId Public ID of the image
     */
    public void deleteImage(String publicId) throws IOException {
        cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
    }

    /**
     * Get optimized image URL with transformations
     * @param imageUrl Original Cloudinary URL
     * @param width Desired width
     * @param height Desired height
     * @return Optimized image URL
     */
    public String getOptimizedImageUrl(String imageUrl, Integer width, Integer height) {
        if (imageUrl == null || !imageUrl.contains("cloudinary.com")) {
            return imageUrl;
        }

        // Extract public_id from URL if needed
        // For now, just return the URL with transformations
        if (width != null || height != null) {
            String baseUrl = imageUrl.split("/v\\d+/")[0];
            String publicId = imageUrl.substring(imageUrl.lastIndexOf("/") + 1).split("\\.")[0];
            
            StringBuilder url = new StringBuilder(baseUrl);
            url.append("/image/upload");
            if (width != null || height != null) {
                url.append("/w_").append(width != null ? width : "auto");
                url.append(",h_").append(height != null ? height : "auto");
                url.append(",c_fill");
            }
            url.append("/v1/").append(publicId);
            
            // Preserve extension
            if (imageUrl.contains(".")) {
                String ext = imageUrl.substring(imageUrl.lastIndexOf("."));
                url.append(ext);
            }
            
            return url.toString();
        }
        
        return imageUrl;
    }
}

