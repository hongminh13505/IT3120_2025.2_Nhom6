package com.bookstore.controller;

import com.bookstore.repository.CouponRepository;
import com.bookstore.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDateTime;

@Controller
public class CartController {

    @Autowired
    private CartService cartService;
    
    @Autowired
    private CouponRepository couponRepository;
    
    @ModelAttribute("cartCount")
    public int cartCount() {
        return cartService.getItems().stream().mapToInt(item -> item.getQuantity()).sum();
    }

    @GetMapping("/cart")
    public String viewCart(Model model) {
        model.addAttribute("cartItems", cartService.getItems());
        model.addAttribute("total", cartService.getTotal());
        model.addAttribute("activeCoupons", couponRepository.findByIsActiveTrue());
        return "cart";
    }

    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long bookId) {
        cartService.addToCart(bookId, 1);
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam Long bookId) {
        cartService.removeFromCart(bookId);
        return "redirect:/cart";
    }

    @PostMapping("/cart/updateQty")
    public String updateQty(@RequestParam Long bookId, @RequestParam int quantity) {
        cartService.updateQuantity(bookId, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/cart/applyPromo")
    public String applyPromo(@RequestParam String code) {
        cartService.setAppliedPromoCode(code);
        return "redirect:/cart";
    }
}
