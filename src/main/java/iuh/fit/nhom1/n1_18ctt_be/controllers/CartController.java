package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.dtos.CartItemDTO;
import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/user/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public String viewCart(Model model, @AuthenticationPrincipal User user) {
        List<CartItemDTO> cartItems = cartService.getCartItems(user);
        BigDecimal cartTotal = cartService.getCartTotal(user);
        int cartItemCount = cartService.getCartItemCount(user);

        model.addAttribute("cartItems", cartItems);
        model.addAttribute("cartTotal", cartTotal);
        model.addAttribute("cartItemCount", cartItemCount);
        model.addAttribute("pageTitle", "Giỏ hàng");

        return "user/cart";
    }

    @PostMapping("/add")
    public String addToCart(@RequestParam("productId") Long productId,
                           @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                           @AuthenticationPrincipal User user,
                           RedirectAttributes redirectAttributes) {
        try {
            cartService.addToCart(user, productId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm sản phẩm vào giỏ hàng!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi thêm sản phẩm vào giỏ hàng.");
        }

        return "redirect:/product/" + productId;
    }

    @PostMapping("/update")
    public String updateQuantity(@RequestParam("productId") Long productId,
                                @RequestParam("quantity") int quantity,
                                @AuthenticationPrincipal User user,
                                RedirectAttributes redirectAttributes) {
        try {
            cartService.updateQuantity(user, productId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật số lượng!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi cập nhật số lượng.");
        }

        return "redirect:/user/cart";
    }

    @PostMapping("/remove")
    public String removeFromCart(@RequestParam("productId") Long productId,
                                @AuthenticationPrincipal User user,
                                RedirectAttributes redirectAttributes) {
        try {
            cartService.removeFromCart(user, productId);
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa sản phẩm khỏi giỏ hàng!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi xóa sản phẩm.");
        }

        return "redirect:/user/cart";
    }

    @GetMapping("/count")
    @ResponseBody
    public int getCartCount(@AuthenticationPrincipal User user) {
        if (user == null) {
            return 0;
        }
        return cartService.getCartItemCount(user);
    }

    @PostMapping("/add-ajax")
    @ResponseBody
    public java.util.Map<String, Object> addToCartAjax(@RequestBody java.util.Map<String, Object> request,
                                                      @AuthenticationPrincipal User user) {
        java.util.Map<String, Object> response = new java.util.HashMap<>();
        
        if (user == null) {
            response.put("success", false);
            response.put("message", "Vui lòng đăng nhập để thêm sản phẩm vào giỏ hàng");
            return response;
        }
        
        try {
            Long productId = Long.valueOf(request.get("productId").toString());
            int quantity = request.containsKey("quantity") ? 
                Integer.parseInt(request.get("quantity").toString()) : 1;
            
            cartService.addToCart(user, productId, quantity);
            response.put("success", true);
            response.put("message", "Đã thêm sản phẩm vào giỏ hàng!");
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Có lỗi xảy ra khi thêm sản phẩm vào giỏ hàng.");
        }
        
        return response;
    }

    @PostMapping("/add-config")
    public String addConfigToCart(@RequestParam("configId") Long configId,
                                 @RequestParam(value = "redirectToCheckout", required = false) String redirectToCheckout,
                                 @AuthenticationPrincipal User user,
                                 RedirectAttributes redirectAttributes) {
        try {
            cartService.addConfigToCart(user, configId);
            
            // If redirectToCheckout is set, redirect to checkout page
            if (redirectToCheckout != null && redirectToCheckout.equals("true")) {
                redirectAttributes.addFlashAttribute("successMessage", "Đã thêm toàn bộ linh kiện vào giỏ hàng!");
                return "redirect:/user/checkout";
            }
            
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm toàn bộ linh kiện vào giỏ hàng!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Có lỗi xảy ra khi thêm cấu hình vào giỏ hàng.");
        }

        return "redirect:/config/" + configId;
    }
}

