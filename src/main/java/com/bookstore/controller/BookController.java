package com.bookstore.controller;

import com.bookstore.entity.Book;
import com.bookstore.entity.Review;
import com.bookstore.entity.User;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.ReviewRepository;
import com.bookstore.repository.UserRepository;
import com.bookstore.repository.CouponRepository;
import com.bookstore.entity.Coupon;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

@Controller
public class BookController {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private com.bookstore.repository.FlashSaleRepository flashSaleRepo;

    @GetMapping("/book/{slug}")
    public String getBookDetail(@PathVariable("slug") String slug, Model model) {
        Optional<Book> bookOpt = bookRepository.findBySlug(slug);
        if (bookOpt.isEmpty()) {
            return "redirect:/";
        }
        Book book = bookOpt.get();

        // Simulate sold quantity for UI
        book.setSoldQuantity((int) (Math.random() * 100) + 10);

        // Flash Sale Price override for UI display
        java.math.BigDecimal activePrice = book.getSalePrice();
        List<com.bookstore.entity.FlashSale> activeFlashSales = flashSaleRepo.findActiveFlashSalesWithItems(java.time.LocalDateTime.now());
        if (!activeFlashSales.isEmpty()) {
            com.bookstore.entity.FlashSale flashSale = activeFlashSales.get(0);
            for (com.bookstore.entity.FlashSaleItem item : flashSale.getItems()) {
                if (item.getBook().getId().equals(book.getId())) {
                    activePrice = item.getFlashPrice();
                    model.addAttribute("flashSaleEndTime", flashSale.getEndTime().toString());
                    break;
                }
            }
        }
        model.addAttribute("activePrice", activePrice);

        // Calculate discount percentage
        int discountPercentage = 0;
        if (book.getBasePrice() != null && activePrice != null && book.getBasePrice().doubleValue() > activePrice.doubleValue()) {
            discountPercentage = (int) Math.round((book.getBasePrice().doubleValue() - activePrice.doubleValue()) / book.getBasePrice().doubleValue() * 100);
        }

        // Fetch Reviews
        List<Review> reviews = reviewRepository.findByBookIdOrderByCreatedAtDesc(book.getId());
        double avgRating = 0;
        int[] starCounts = new int[6]; // index 1-5 store counts

        if (!reviews.isEmpty()) {
            double sum = 0;
            for (Review r : reviews) {
                sum += r.getRating();
                if(r.getRating() >= 1 && r.getRating() <= 5) {
                    starCounts[r.getRating()]++;
                }
            }
            avgRating = Math.round((sum / reviews.size()) * 10.0) / 10.0;
        }

        // Delivery estimate logic
        java.time.LocalDate deliveryDate = java.time.LocalDate.now().plusDays(2);
        String[] days = {"Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
        String dayOfWeek = days[deliveryDate.getDayOfWeek().getValue() % 7];
        String deliveryEstimate = dayOfWeek + " - " + deliveryDate.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));
        model.addAttribute("deliveryEstimate", deliveryEstimate);

        // Coupons logic
        List<Coupon> coupons = couponRepository.findAll();
        model.addAttribute("coupons", coupons);

        model.addAttribute("book", book);
        model.addAttribute("discountPercentage", discountPercentage);
        model.addAttribute("reviews", reviews);
        model.addAttribute("avgRating", avgRating);
        model.addAttribute("starCounts", starCounts);
        model.addAttribute("totalReviews", reviews.size());

        return "book-detail";
    }

    @PostMapping("/book/{slug}/review")
    public String submitReview(@PathVariable("slug") String slug, 
                               @RequestParam("rating") Integer rating, 
                               @RequestParam("comment") String comment, 
                               Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        
        Optional<Book> bookOpt = bookRepository.findBySlug(slug);
        Optional<User> userOpt = userRepository.findByEmail(principal.getName());
        
        if (bookOpt.isPresent() && userOpt.isPresent()) {
            Book book = bookOpt.get();
            User user = userOpt.get();
            
            Review review = new Review();
            review.setBook(book);
            review.setUser(user);
            review.setRating(rating);
            review.setComment(comment);
            
            reviewRepository.save(review);
        }
        
        return "redirect:/book/" + slug;
    }
}
