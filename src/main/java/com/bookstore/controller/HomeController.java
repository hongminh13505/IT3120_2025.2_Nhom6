package com.bookstore.controller;

import com.bookstore.entity.Book;
import com.bookstore.entity.Category;
import com.bookstore.entity.FlashSale;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.FlashSaleRepository;
import com.bookstore.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    @Autowired
    private BookRepository bookRepository;
    
    @Autowired
    private CartService cartService;

    @Autowired
    private FlashSaleRepository flashSaleRepo;

    @Autowired
    private com.bookstore.repository.OrderItemRepository orderItemRepo;

    @Autowired
    private com.bookstore.repository.PublisherRepository publisherRepo;

    @Autowired
    private com.bookstore.repository.OrderRepository orderRepository;

    @ModelAttribute("cartCount")
    public int cartCount() {
        return cartService.getItems().stream().mapToInt(item -> item.getQuantity()).sum();
    }

    @ModelAttribute("flashSaleMap")
    public java.util.Map<Long, com.bookstore.entity.FlashSaleItem> flashSaleMap() {
        List<FlashSale> activeFlashSales = flashSaleRepo.findActiveFlashSalesWithItems(LocalDateTime.now());
        java.util.Map<Long, com.bookstore.entity.FlashSaleItem> map = new java.util.HashMap<>();
        if (!activeFlashSales.isEmpty()) {
            for (com.bookstore.entity.FlashSaleItem item : activeFlashSales.get(0).getItems()) {
                map.put(item.getBook().getId(), item);
            }
        }
        return map;
    }

    @Autowired
    private com.bookstore.repository.CategoryRepository categoryRepo;

    @GetMapping("/")
    public String home(Model model) {
        // Flash Sale
        List<FlashSale> activeFlashSales = flashSaleRepo.findActiveFlashSalesWithItems(LocalDateTime.now());
        List<Long> flashSaleBookIds = new java.util.ArrayList<>();
        if (!activeFlashSales.isEmpty()) {
            FlashSale flashSale = activeFlashSales.get(0);
            model.addAttribute("flashSale", flashSale);
            model.addAttribute("flashSaleItems", flashSale.getItems());
            model.addAttribute("flashSaleEndTime", flashSale.getEndTime().toString());
            flashSaleBookIds = flashSale.getItems().stream()
                    .map(item -> item.getBook().getId())
                    .collect(Collectors.toList());
        }
        
        final List<Long> finalFlashSaleBookIds = flashSaleBookIds;
        
        List<Book> books = bookRepository.findAllByIsActiveTrue();
        
        List<Book> nonFlashSaleBooks = books;
        
        // Sorting or categorizing
        // 1. Sách bán chạy nhất (toàn thời gian)
        List<Book> bestSellers = orderItemRepo.findTopSellingBooks(java.time.LocalDateTime.of(2000, 1, 1, 0, 0), org.springframework.data.domain.PageRequest.of(0, 12));
        
        if (bestSellers.isEmpty()) {
            bestSellers = nonFlashSaleBooks.stream().limit(12).collect(Collectors.toList());
        }
        
        // 2. Sách mới cập nhật (xếp theo ID giảm dần)
        List<Book> newBooks = nonFlashSaleBooks.stream()
            .sorted((b1, b2) -> b2.getId().compareTo(b1.getId()))
            .limit(12)
            .collect(Collectors.toList());
        
        // 3. Xu Hướng Theo Tuần (dựa vào 50 đơn hàng gần nhất)
        List<com.bookstore.entity.Order> recentOrders = orderRepository.findAll(
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"))
                .stream().limit(50).collect(Collectors.toList());
        
        java.util.Map<Book, Integer> recentSales = new java.util.HashMap<>();
        recentOrders.forEach(o -> {
            if (o.getStatus() != com.bookstore.entity.OrderStatus.CANCELLED) {
                o.getItems().forEach(oi -> {
                    if (oi.getBook() != null) {
                        recentSales.merge(oi.getBook(), oi.getQuantity() != null ? oi.getQuantity() : 0, Integer::sum);
                    }
                });
            }
        });
        
        List<Book> trendingWeekly = recentSales.entrySet().stream()
                .sorted(java.util.Map.Entry.<Book, Integer>comparingByValue().reversed())
                .map(java.util.Map.Entry::getKey)
                .limit(12)
                .collect(Collectors.toList());
        
        if (trendingWeekly.isEmpty()) {
            trendingWeekly = newBooks; // fallback
        }
        
        // 4. Sách HOT - Giảm Sốc (Sắp xếp theo % giảm giá)
        List<Book> hotDiscountBooks = nonFlashSaleBooks.stream()
                .filter(b -> b.getDiscountPercentage() > 0 && !finalFlashSaleBookIds.contains(b.getId()))
                .sorted((b1, b2) -> Integer.compare(b2.getDiscountPercentage(), b1.getDiscountPercentage()))
                .limit(12).collect(Collectors.toList());
        
        if (hotDiscountBooks.isEmpty()) {
            hotDiscountBooks = nonFlashSaleBooks.stream().limit(12).collect(Collectors.toList());
        }
        
        model.addAttribute("categories", categoryRepo.findAll());
        model.addAttribute("bestSellers", bestSellers);
        model.addAttribute("newBooks", newBooks);
        model.addAttribute("trendingWeekly", trendingWeekly);
        model.addAttribute("hotDiscountBooks", hotDiscountBooks);
        return "index";
    }

    @GetMapping("/publisher/{slug}")
    public String booksByPublisher(@org.springframework.web.bind.annotation.PathVariable("slug") String slug, Model model) {
        List<Book> books = bookRepository.findAllByPublisherSlugAndIsActiveTrue(slug);
        model.addAttribute("books", books);
        model.addAttribute("keyword", "Nhà xuất bản"); // Treat as search state in template
        model.addAttribute("categories", categoryRepo.findAll());
        return "index";
    }

    @GetMapping("/category/{slug}")
    public String booksByCategory(@org.springframework.web.bind.annotation.PathVariable("slug") String slug, 
                                  @RequestParam(defaultValue = "1") int page, 
                                  Model model) {
        Category cat = categoryRepo.findBySlug(slug);
        if (cat == null) {
            return "redirect:/";
        }
        
        // 24 items per page = 4 rows of 6 items
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page - 1, 24);
        org.springframework.data.domain.Page<Book> bookPage = bookRepository.findAllByCategorySlugAndIsActiveTrue(slug, pageable);
        
        List<Book> booksToDisplay = bookPage.getContent();
        
        model.addAttribute("books", booksToDisplay);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookPage.getTotalPages());
        model.addAttribute("keyword", "Danh mục: " + cat.getName()); 
        model.addAttribute("categorySlug", slug);
        model.addAttribute("categories", categoryRepo.findAll());
        return "index";
    }
    
    @GetMapping("/search")
    public String search(@RequestParam("keyword") String keyword, 
                         @RequestParam(defaultValue = "1") int page, 
                         Model model) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page - 1, 24);
        org.springframework.data.domain.Page<Book> bookPage = bookRepository.findByTitleContainingIgnoreCaseAndIsActiveTrue(keyword, pageable);
        
        List<Book> booksToDisplay = bookPage.getContent();
        
        model.addAttribute("books", booksToDisplay);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookPage.getTotalPages());
        model.addAttribute("categories", categoryRepo.findAll());
        return "index";
    }
    
}
