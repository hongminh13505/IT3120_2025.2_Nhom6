package com.bookstore.controller;

import com.bookstore.entity.Review;
import com.bookstore.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reviews")
public class AdminReviewController {

    @Autowired
    private ReviewRepository reviewRepository;

    @GetMapping
    public String listReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) Integer rating,
            Model model) {
        
        Pageable pageable = PageRequest.of(page, 10, Sort.by("createdAt").descending());
        
        // Handle postgres compatibility for keyword
        String searchKeyword = (keyword == null || keyword.trim().isEmpty()) ? "" : keyword.trim();
        
        Page<Review> reviewsPage = reviewRepository.findByFilters(searchKeyword, rating, pageable);

        model.addAttribute("reviewsPage", reviewsPage);
        model.addAttribute("keyword", searchKeyword);
        model.addAttribute("selectedRating", rating);
        model.addAttribute("currentPage", "reviews"); // for sidebar active state

        return "admin/reviews";
    }

    @PostMapping("/{id}/toggle-visibility")
    public String toggleVisibility(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Review review = reviewRepository.findById(id).orElse(null);
        if (review != null) {
            review.setIsVisible(review.getIsVisible() == null ? false : !review.getIsVisible());
            reviewRepository.save(review);
            redirectAttributes.addFlashAttribute("successMsg", 
                review.getIsVisible() ? "Đã hiển thị lại bình luận thành công!" : "Đã ẩn bình luận thành công!");
        } else {
            redirectAttributes.addFlashAttribute("errorMsg", "Không tìm thấy đánh giá!");
        }
        return "redirect:/admin/reviews";
    }
}
