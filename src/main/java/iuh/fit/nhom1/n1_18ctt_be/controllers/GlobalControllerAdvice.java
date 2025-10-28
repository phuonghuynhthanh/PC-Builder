package iuh.fit.nhom1.n1_18ctt_be.controllers;

import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.services.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalControllerAdvice {

    private final CartService cartService;

    @ModelAttribute("cartItemCount")
    public int getCartItemCount(@AuthenticationPrincipal User user) {
        if (user != null) {
            return cartService.getCartItemCount(user);
        }
        return 0;
    }

    @ModelAttribute("currentUser")
    public User getCurrentUser(@AuthenticationPrincipal User user) {
        return user;
    }
}

