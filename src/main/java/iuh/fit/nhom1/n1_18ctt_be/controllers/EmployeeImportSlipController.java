package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlip;
import iuh.fit.nhom1.n1_18ctt_be.models.ImportSlipDetail;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.SlipStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipDetailRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.ImportSlipRepository;
import iuh.fit.nhom1.n1_18ctt_be.services.CloudinaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Slf4j
@Controller
@RequestMapping("/employee/importslips")
@RequiredArgsConstructor
public class EmployeeImportSlipController {

    private final ImportSlipRepository importSlipRepository;
    private final ImportSlipDetailRepository importSlipDetailRepository;
    private final CloudinaryService cloudinaryService;

    /**
     * READ: Hiển thị danh sách phiếu nhập có status = CREATED
     */
    @GetMapping
    public String listImportSlips(Model model) {
        List<ImportSlip> importSlips = importSlipRepository.findByStatus(SlipStatus.CREATED);
        model.addAttribute("importSlips", importSlips);
        return "employee/importslips/list";
    }

    /**
     * READ: Hiển thị chi tiết phiếu nhập với form nhập số lượng và upload ảnh
     */
    @GetMapping("/{id}")
    public String viewImportSlipDetail(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<ImportSlip> importSlipOpt = importSlipRepository.findByIdWithRelations(id);
        
        if (importSlipOpt.isPresent()) {
            ImportSlip importSlip = importSlipOpt.get();
            
            // Chỉ cho phép xem và xác nhận phiếu nhập có status = CREATED
            if (importSlip.getStatus() != SlipStatus.CREATED) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "Chỉ có thể xác nhận phiếu nhập ở trạng thái 'Mới tạo'!");
                return "redirect:/employee/importslips";
            }
            
            model.addAttribute("importSlip", importSlip);
            model.addAttribute("pageTitle", "Xác nhận Phiếu nhập #" + importSlip.getImportSlipId());
            return "employee/importslips/confirm";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu nhập với ID: " + id);
            return "redirect:/employee/importslips";
        }
    }

    /**
     * UPDATE: Xác nhận phiếu nhập
     * Employee nhập số lượng thực tế và upload hình ảnh cho mỗi linh kiện
     * Hệ thống tự động quyết định CONFIRMED_FULL hoặc CONFIRMED_PARTIAL
     */
    @Transactional
    @PostMapping("/{id}/confirm")
    public String confirmImportSlip(@PathVariable("id") Long id,
                                     @RequestParam("actualQuantities") List<Integer> actualQuantities,
                                     @RequestParam("evidenceImages") List<MultipartFile> evidenceImages,
                                     RedirectAttributes redirectAttributes) {
        Optional<ImportSlip> importSlipOpt = importSlipRepository.findByIdWithRelations(id);
        
        if (importSlipOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu nhập với ID: " + id);
            return "redirect:/employee/importslips";
        }
        
        ImportSlip importSlip = importSlipOpt.get();
        
        // Chỉ cho phép xác nhận phiếu nhập có status = CREATED
        if (importSlip.getStatus() != SlipStatus.CREATED) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Chỉ có thể xác nhận phiếu nhập ở trạng thái 'Mới tạo'!");
            return "redirect:/employee/importslips/" + id;
        }
        
        List<ImportSlipDetail> details = importSlip.getImportSlipDetails();
        
        // Validation: Kiểm tra số lượng detail
        if (details == null || details.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Phiếu nhập không có chi tiết sản phẩm!");
            return "redirect:/employee/importslips/" + id;
        }
        
        // Validation: Kiểm tra số lượng input phải bằng số lượng detail
        if (actualQuantities.size() != details.size() || evidenceImages.size() != details.size()) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Số lượng dữ liệu nhập không khớp với số lượng linh kiện trong phiếu nhập!");
            return "redirect:/employee/importslips/" + id;
        }
        
        try {
            // Validate và lưu actualQuantity và evidenceImage cho mỗi detail
            for (int i = 0; i < details.size(); i++) {
                ImportSlipDetail detail = details.get(i);
                Integer actualQuantity = actualQuantities.get(i);
                MultipartFile evidenceImage = evidenceImages.get(i);
                
                // Validation: actualQuantity phải >= 0
                if (actualQuantity == null || actualQuantity < 0) {
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "Số lượng thực tế phải >= 0 cho linh kiện: " + 
                        (detail.getProduct() != null ? detail.getProduct().getProductName() : "N/A"));
                    return "redirect:/employee/importslips/" + id;
                }
                
                // Validation: evidenceImage phải có và là hình ảnh
                if (evidenceImage == null || evidenceImage.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "Vui lòng upload hình ảnh minh chứng cho linh kiện: " + 
                        (detail.getProduct() != null ? detail.getProduct().getProductName() : "N/A"));
                    return "redirect:/employee/importslips/" + id;
                }
                
                String contentType = evidenceImage.getContentType();
                if (contentType == null || !contentType.startsWith("image/")) {
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "File hình ảnh minh chứng phải là hình ảnh (JPG, PNG, etc.) cho linh kiện: " + 
                        (detail.getProduct() != null ? detail.getProduct().getProductName() : "N/A"));
                    return "redirect:/employee/importslips/" + id;
                }
                
                // Upload hình ảnh lên Cloudinary
                String imageUrl = cloudinaryService.uploadImage(evidenceImage);
                
                // Lưu actualQuantity và evidenceImageUrl
                detail.setActualQuantity(actualQuantity);
                detail.setEvidenceImageUrl(imageUrl);
                importSlipDetailRepository.save(detail);
                
                log.info("Đã lưu số lượng thực tế {} và hình ảnh minh chứng cho linh kiện {}", 
                    actualQuantity, detail.getProduct() != null ? detail.getProduct().getProductName() : "N/A");
            }
            
            // Xác định trạng thái mới dựa trên so sánh actualQuantity với quantity
            boolean allFull = true;
            for (int i = 0; i < details.size(); i++) {
                ImportSlipDetail detail = details.get(i);
                Integer actualQuantity = actualQuantities.get(i);
                if (actualQuantity < detail.getQuantity()) {
                    allFull = false;
                    break;
                }
            }
            
            SlipStatus newStatus = allFull ? SlipStatus.CONFIRMED_FULL : SlipStatus.CONFIRMED_PARTIAL;
            
            // Cập nhật trạng thái phiếu nhập
            importSlip.setStatus(newStatus);
            importSlipRepository.save(importSlip);
            
            log.info("Xác nhận phiếu nhập ID: {} thành công. Trạng thái: {}", id, newStatus);
            redirectAttributes.addFlashAttribute("successMessage", 
                "Xác nhận phiếu nhập thành công! Trạng thái: " + 
                (newStatus == SlipStatus.CONFIRMED_FULL ? "Xác nhận đủ" : "Xác nhận thiếu"));
            
        } catch (Exception e) {
            log.error("Lỗi khi xác nhận phiếu nhập ID: {}", id, e);
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Lỗi khi xác nhận phiếu nhập: " + e.getMessage());
            return "redirect:/employee/importslips/" + id;
        }
        
        return "redirect:/employee/importslips";
    }
}
