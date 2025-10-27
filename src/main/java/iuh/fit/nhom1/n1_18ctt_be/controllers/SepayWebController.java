package iuh.fit.nhom1.n1_18ctt_be.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/sepay")
@RequiredArgsConstructor
public class SepayWebController {

    @GetMapping("/payment")
    public String showPaymentPage(@RequestParam(value = "orderId", required = false) Long orderId, 
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        // Validate orderId
        if (orderId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Không tìm thấy mã đơn hàng. Vui lòng thử lại.");
            return "redirect:/user/checkout";
        }
        
        model.addAttribute("orderId", orderId);
        return "sepay/payment";
    }
}

