package com.bookstore.controller;

import com.bookstore.service.CartService;
import com.bookstore.repository.CategoryRepository;
import com.bookstore.entity.Category;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.util.List;

@ControllerAdvice
public class GlobalControllerAdvice {

    @Autowired
    private CartService cartService;

    @Autowired
    private CategoryRepository categoryRepo;

    @Autowired
    private com.bookstore.repository.NotificationRepository notificationRepo;

    @Autowired
    private com.bookstore.repository.UserRepository userRepo;

    @ModelAttribute("cartCount")
    public int cartCount() {
        if (cartService.getItems() == null) {
            return 0;
        }
        return cartService.getItems().stream().mapToInt(item -> item.getQuantity()).sum();
    }

    @ModelAttribute("notificationCount")
    public int notificationCount() {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")) {
            com.bookstore.entity.User user = userRepo.findByEmail(auth.getName()).orElse(null);
            if (user != null) {
                return notificationRepo.countByUserOrGlobalAndIsReadFalse(user);
            }
        }
        return 0;
    }

    @ModelAttribute("latestNotifications")
    public List<com.bookstore.entity.Notification> latestNotifications() {
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser")) {
            com.bookstore.entity.User user = userRepo.findByEmail(auth.getName()).orElse(null);
            if (user != null) {
                return notificationRepo.findTop5ByUserOrGlobalOrderByCreatedAtDesc(user, org.springframework.data.domain.PageRequest.of(0, 5));
            }
        }
        return java.util.Collections.emptyList();
    }

    @ModelAttribute("globalCategories")
    public List<Category> globalCategories() {
        return categoryRepo.findAll();
    }
}
