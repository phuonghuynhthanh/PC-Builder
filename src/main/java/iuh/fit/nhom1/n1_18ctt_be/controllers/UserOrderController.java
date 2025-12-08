package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.Order;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.OrderType;
import iuh.fit.nhom1.n1_18ctt_be.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/user/orders")
@RequiredArgsConstructor
public class UserOrderController {

    private final OrderRepository orderRepository;

    @GetMapping
    public String listOrders(@AuthenticationPrincipal User user, Model model) {
        // Security check: user should not be null due to security config, but add check for safety
        if (user == null) {
            return "redirect:/user/login";
        }
        
        List<Order> orders = orderRepository.findByUserOrderByOrderDateDesc(user);
        model.addAttribute("orders", orders);
        model.addAttribute("pageTitle", "Đơn hàng của tôi");
        model.addAttribute("orderTypes", OrderType.values());
        return "user/orders";
    }

    @GetMapping("/{orderId}")
    public String viewOrder(@PathVariable Long orderId,
                           @AuthenticationPrincipal User user,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        // Validate orderId
        if (orderId == null || orderId <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mã đơn hàng không hợp lệ");
            return "redirect:/user/orders";
        }
        
        // Security check: user should not be null due to security config, but add check for safety
        if (user == null) {
            return "redirect:/user/login";
        }
        
        Optional<Order> orderOpt = orderRepository.findByIdWithRelations(orderId);
        
        if (orderOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng");
            return "redirect:/user/orders";
        }

        Order order = orderOpt.get();
        
        // Kiểm tra order có user không (null safety)
        if (order.getUser() == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đơn hàng không hợp lệ");
            return "redirect:/user/orders";
        }
        
        // Kiểm tra user có phải chủ đơn hàng không
        if (!order.getUser().getUserId().equals(user.getUserId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền xem đơn hàng này");
            return "redirect:/user/orders";
        }

        model.addAttribute("order", order);
        model.addAttribute("pageTitle", "Chi tiết đơn hàng #" + orderId);
        model.addAttribute("orderTypes", OrderType.values());
        return "user/order-confirmation";
    }
}

