package com.bookstore.controller;

import com.bookstore.entity.Book;
import com.bookstore.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Controller
@RequestMapping("/admin/book-discounts")
public class AdminBookDiscountController {

    @Autowired
    private BookRepository bookRepository;

    @GetMapping
    public String listBookDiscounts(@RequestParam(defaultValue = "0") int page, 
                                    @RequestParam(defaultValue = "") String keyword,
                                    Model model) {
        Page<Book> booksPage;
        if (keyword != null && !keyword.isBlank()) {
            booksPage = bookRepository.findByTitleContainingIgnoreCase(keyword,
                    PageRequest.of(page, 15, Sort.by(Sort.Direction.DESC, "id")));
        } else {
            booksPage = bookRepository.findAll(PageRequest.of(page, 15, Sort.by(Sort.Direction.DESC, "id")));
        }
        model.addAttribute("booksPage", booksPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("activeMenu", "book-discounts");
        return "admin/book_discounts";
    }

    @PostMapping("/update")
    @Transactional
    public String updateDiscount(@RequestParam Long id, 
                                 @RequestParam Integer discountPercentage, 
                                 RedirectAttributes redirectAttributes) {
        bookRepository.findById(id).ifPresent(book -> {
            if (discountPercentage != null && discountPercentage >= 0 && discountPercentage <= 100) {
                if (discountPercentage == 0) {
                    book.setSalePrice(null); // Không giảm giá
                } else {
                    BigDecimal base = book.getBasePrice();
                    if (base != null) {
                        BigDecimal discountMultiplier = new BigDecimal(100 - discountPercentage).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                        BigDecimal salePrice = base.multiply(discountMultiplier).setScale(2, RoundingMode.HALF_UP);
                        book.setSalePrice(salePrice);
                    }
                }
                bookRepository.save(book);
                redirectAttributes.addFlashAttribute("successMsg", "Đã cập nhật giảm giá cho sách: " + book.getTitle());
            } else {
                redirectAttributes.addFlashAttribute("errorMsg", "Phần trăm giảm giá không hợp lệ (0-100)!");
            }
        });
        return "redirect:/admin/book-discounts";
    }
}
