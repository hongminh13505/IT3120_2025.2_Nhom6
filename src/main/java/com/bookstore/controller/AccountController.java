package com.bookstore.controller;

import com.bookstore.entity.Order;
import com.bookstore.entity.User;
import com.bookstore.repository.OrderRepository;
import com.bookstore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.util.List;

@Controller
public class AccountController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @GetMapping("/account")
    public String viewAccount(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";
        
        User user = userRepository.findByEmail(principal.getName()).orElse(null);
        if (user == null) return "redirect:/login";
        
        model.addAttribute("user", user);
        return "account";
    }

    @PostMapping("/account/update")
    public String updateAccount(
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String phone,
            Principal principal,
            Model model) {
        
        if (principal == null) return "redirect:/login";
        
        User user = userRepository.findByEmail(principal.getName()).orElse(null);
        if (user != null) {
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setPhone(phone);
            userRepository.save(user);
            model.addAttribute("successMsg", "Cập nhật hồ sơ thành công!");
            model.addAttribute("user", user);
        }
        
        return "account";
    }

    @GetMapping("/orders")
    public String viewOrders(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";
        
        User user = userRepository.findByEmail(principal.getName()).orElse(null);
        if (user == null) return "redirect:/login";
        
        List<Order> orders = orderRepository.findByUserOrderByCreatedAtDesc(user);
        
        model.addAttribute("user", user);
        model.addAttribute("orders", orders);
        return "orders";
    }
}
