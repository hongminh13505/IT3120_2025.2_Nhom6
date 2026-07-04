package com.bookstore.controller;

import com.bookstore.entity.*;
import com.bookstore.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private AuthorRepository authorRepository;
    @Autowired
    private PublisherRepository publisherRepository;
    @Autowired
    private CouponRepository couponRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private OrderItemRepository orderItemRepository;
    @Autowired
    private com.bookstore.repository.NotificationRepository notificationRepository;

    // ===================== DASHBOARD =====================
    @GetMapping({ "/", "/dashboard" })
    public String dashboard(Model model) {
        long totalBooks = bookRepository.count();
        long totalUsers = userRepository.count();
        long totalOrders = orderRepository.count();

        List<Order> allOrders = orderRepository.findAll();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Order stats by status
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay().minusNanos(1);

        long ordersToday = allOrders.stream()
                .filter(o -> o.getCreatedAt() != null
                        && !o.getCreatedAt().isBefore(startOfDay)
                        && !o.getCreatedAt().isAfter(endOfDay))
                .count();
        long ordersProcessing = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PROCESSING || o.getStatus() == OrderStatus.PENDING)
                .count();
        long ordersCompleted = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .count();
        long ordersCancelled = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.CANCELLED)
                .count();

        // Chart Data Calculation
        List<String> dayLabels = new java.util.ArrayList<>();
        List<BigDecimal> dayData = new java.util.ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dayLabels.add(d.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")));
            BigDecimal sum = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .filter(o -> o.getCreatedAt() != null && o.getCreatedAt().toLocalDate().equals(d))
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            dayData.add(sum);
        }

        List<String> weekLabels = new java.util.ArrayList<>();
        List<BigDecimal> weekData = new java.util.ArrayList<>();
        for (int i = 4; i >= 0; i--) {
            LocalDate endOfWeek = today.minusWeeks(i).with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY));
            LocalDate startOfWeek = endOfWeek.minusDays(6);
            weekLabels.add(startOfWeek.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")) + "-" + endOfWeek.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")));
            BigDecimal sum = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .filter(o -> o.getCreatedAt() != null && !o.getCreatedAt().toLocalDate().isBefore(startOfWeek) && !o.getCreatedAt().toLocalDate().isAfter(endOfWeek))
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            weekData.add(sum);
        }

        List<String> monthLabels = new java.util.ArrayList<>();
        List<BigDecimal> monthData = new java.util.ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            java.time.YearMonth ym = java.time.YearMonth.now().minusMonths(i);
            monthLabels.add("T" + ym.getMonthValue());
            BigDecimal sum = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .filter(o -> o.getCreatedAt() != null && java.time.YearMonth.from(o.getCreatedAt()).equals(ym))
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            monthData.add(sum);
        }

        List<String> yearLabels = new java.util.ArrayList<>();
        List<BigDecimal> yearData = new java.util.ArrayList<>();
        for (int i = 4; i >= 0; i--) {
            int y = today.getYear() - i;
            yearLabels.add(String.valueOf(y));
            BigDecimal sum = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .filter(o -> o.getCreatedAt() != null && o.getCreatedAt().getYear() == y)
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            yearData.add(sum);
        }

        // Recent orders (10 newest to fill the vertical space)
        List<Order> recentOrders = orderRepository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .limit(10)
                .collect(java.util.stream.Collectors.toList());

        // Best selling books (top 5 by actual sold quantity)
        java.util.Map<Book, Integer> bookSales = new java.util.HashMap<>();
        allOrders.stream()
            .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
            .flatMap(o -> o.getItems() != null ? o.getItems().stream() : java.util.stream.Stream.empty())
            .forEach(oi -> {
                if (oi.getBook() != null) {
                    bookSales.merge(oi.getBook(), oi.getQuantity() != null ? oi.getQuantity() : 0, Integer::sum);
                }
            });
            
        List<Book> bestSellingBooks = bookSales.entrySet().stream()
            .sorted(java.util.Map.Entry.<Book, Integer>comparingByValue().reversed())
            .limit(6)
            .map(entry -> {
                Book b = entry.getKey();
                b.setSoldQuantity(entry.getValue());
                return b;
            })
            .collect(java.util.stream.Collectors.toList());

        // Low stock books (stockQuantity <= 5)
        List<Book> lowStockBooks = bookRepository.findAll().stream()
                .filter(b -> b.getStockQuantity() != null && b.getStockQuantity() <= 5)
                .sorted(java.util.Comparator.comparingInt(Book::getStockQuantity))
                .limit(7)
                .collect(java.util.stream.Collectors.toList());

        // COD transactions still PENDING (cần xử lý)
        List<Transaction> pendingCodTx = transactionRepository.findAll().stream()
                .filter(t -> t.getPaymentMethod() == PaymentMethod.COD
                          && t.getStatus() == TransactionStatus.PENDING)
                .sorted(java.util.Comparator.comparing(
                        t -> t.getTransactionDate() != null ? t.getTransactionDate() : java.time.LocalDateTime.MIN))
                .limit(10)
                .collect(java.util.stream.Collectors.toList());

        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("ordersToday", ordersToday);
        model.addAttribute("ordersProcessing", ordersProcessing);
        model.addAttribute("ordersCompleted", ordersCompleted);
        model.addAttribute("ordersCancelled", ordersCancelled);
        model.addAttribute("recentOrders", recentOrders);
        model.addAttribute("bestSellingBooks", bestSellingBooks);
        model.addAttribute("lowStockBooks", lowStockBooks);
        model.addAttribute("pendingCodTx", pendingCodTx);
        model.addAttribute("dayLabels", dayLabels);
        model.addAttribute("dayData", dayData);
        model.addAttribute("weekLabels", weekLabels);
        model.addAttribute("weekData", weekData);
        model.addAttribute("monthLabels", monthLabels);
        model.addAttribute("monthData", monthData);
        model.addAttribute("yearLabels", yearLabels);
        model.addAttribute("yearData", yearData);
        model.addAttribute("activeMenu", "dashboard");
        return "admin/dashboard";
    }

    // ===================== BOOKS =====================
    @GetMapping("/books")
    public String booksList(@RequestParam(defaultValue = "0") int page,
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
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("publishers", publisherRepository.findAll());
        model.addAttribute("activeMenu", "books");
        return "admin/books";
    }

    @GetMapping("/books/add")
    public String addBookForm(Model model) {
        model.addAttribute("book", new Book());
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("authors", authorRepository.findAll());
        model.addAttribute("publishers", publisherRepository.findAll());
        model.addAttribute("activeMenu", "books");
        model.addAttribute("formTitle", "Thêm sách mới");
        return "admin/book-form";
    }

    @PostMapping("/books/add")
    @Transactional
    public String addBook(@RequestParam String title,
            @RequestParam(required = false) String slug,
            @RequestParam(required = false) String isbn,
            @RequestParam BigDecimal basePrice,
            @RequestParam(required = false) BigDecimal salePrice,
            @RequestParam(required = false) String coverImageUrl,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) String publisherName,
            @RequestParam(required = false) List<Long> categoryIds,
            @RequestParam(required = false) String categoryNames,
            @RequestParam(required = false) List<Long> authorIds,
            @RequestParam(required = false) String authorNames,
            RedirectAttributes redirectAttributes) {
        try {
            Book book = new Book();
            book.setTitle(title);
            if (slug == null || slug.isBlank()) {
                slug = generateSlug(title);
                if (slug.isBlank())
                    slug = "book-" + System.currentTimeMillis();
            }
            book.setSlug(slug);
            book.setIsbn(isbn);
            book.setBasePrice(basePrice);
            book.setSalePrice(salePrice);
            book.setCoverImageUrl(coverImageUrl);
            book.setDescription(description);
            book.setStockQuantity(0);
            book.setIsActive(true);
            book.setPublicationDate(java.time.LocalDate.now());

            if (publisherId != null) {
                publisherRepository.findById(publisherId).ifPresent(book::setPublisher);
            } else if (publisherName != null && !publisherName.isBlank()) {
                String pName = publisherName.trim();
                Publisher pub = publisherRepository.findByNameIgnoreCase(pName).orElseGet(() -> {
                    Publisher newPub = new Publisher();
                    newPub.setName(pName);
                    newPub.setSlug(generateSlug(pName));
                    return publisherRepository.save(newPub);
                });
                book.setPublisher(pub);
            }

            List<Category> categoriesToSet = new java.util.ArrayList<>();
            if (categoryIds != null) {
                categoriesToSet.addAll(categoryRepository.findAllById(categoryIds));
            }
            if (categoryNames != null && !categoryNames.isBlank()) {
                for (String cName : categoryNames.split(",")) {
                    final String finalCName = cName.trim();
                    if (!finalCName.isEmpty()) {
                        Category cat = categoryRepository.findByNameIgnoreCase(finalCName).orElseGet(() -> {
                            Category newCat = new Category();
                            newCat.setName(finalCName);
                            newCat.setSlug(generateSlug(finalCName));
                            return categoryRepository.save(newCat);
                        });
                        if (!categoriesToSet.contains(cat))
                            categoriesToSet.add(cat);
                    }
                }
            }
            book.setCategories(categoriesToSet);

            List<Author> authorsToSet = new java.util.ArrayList<>();
            if (authorIds != null) {
                authorsToSet.addAll(authorRepository.findAllById(authorIds));
            }
            if (authorNames != null && !authorNames.isBlank()) {
                for (String aName : authorNames.split(",")) {
                    final String finalAName = aName.trim();
                    if (!finalAName.isEmpty()) {
                        Author auth = authorRepository.findByNameIgnoreCase(finalAName).orElseGet(() -> {
                            Author newAuth = new Author();
                            newAuth.setName(finalAName);
                            newAuth.setSlug(generateSlug(finalAName));
                            return authorRepository.save(newAuth);
                        });
                        if (!authorsToSet.contains(auth))
                            authorsToSet.add(auth);
                    }
                }
            }
            book.setAuthors(authorsToSet);

            bookRepository.save(book);
            redirectAttributes.addFlashAttribute("successMsg", "Thêm sách \"" + title + "\" thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMsg", "Lỗi: " + e.getMessage());
        }
        return "redirect:/admin/books";
    }

    @GetMapping("/books/edit/{id}")
    public String editBookForm(@PathVariable Long id, Model model) {
        Optional<Book> bookOpt = bookRepository.findById(id);
        if (bookOpt.isEmpty())
            return "redirect:/admin/books";
        model.addAttribute("book", bookOpt.get());
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("authors", authorRepository.findAll());
        model.addAttribute("publishers", publisherRepository.findAll());
        model.addAttribute("activeMenu", "books");
        model.addAttribute("formTitle", "Sửa sách");
        return "admin/book-form";
    }

    @PostMapping("/books/edit/{id}")
    @Transactional
    public String editBook(@PathVariable Long id,
            @RequestParam String title,
            @RequestParam String slug,
            @RequestParam(required = false) String isbn,
            @RequestParam BigDecimal basePrice,
            @RequestParam(required = false) BigDecimal salePrice,
            @RequestParam(required = false) String coverImageUrl,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) String publisherName,
            @RequestParam(required = false) List<Long> categoryIds,
            @RequestParam(required = false) String authorNames,
            RedirectAttributes redirectAttributes) {
        bookRepository.findById(id).ifPresent(book -> {
            book.setTitle(title);
            book.setSlug(slug);
            book.setIsbn(isbn);
            book.setBasePrice(basePrice);
            book.setSalePrice(salePrice);
            book.setCoverImageUrl(coverImageUrl);
            book.setDescription(description);

            if (publisherId != null) {
                publisherRepository.findById(publisherId).ifPresent(book::setPublisher);
            } else if (publisherName != null && !publisherName.isBlank()) {
                String pName = publisherName.trim();
                Publisher pub = publisherRepository.findByNameIgnoreCase(pName).orElseGet(() -> {
                    Publisher newPub = new Publisher();
                    newPub.setName(pName);
                    newPub.setSlug(generateSlug(pName));
                    return publisherRepository.save(newPub);
                });
                book.setPublisher(pub);
            }

            book.setCategories(categoryIds != null ? categoryRepository.findAllById(categoryIds) : List.of());

            List<Author> authorsToSet = new java.util.ArrayList<>();
            if (authorNames != null && !authorNames.isBlank()) {
                for (String aName : authorNames.split(",")) {
                    final String finalAName = aName.trim();
                    if (!finalAName.isEmpty()) {
                        Author auth = authorRepository.findByNameIgnoreCase(finalAName).orElseGet(() -> {
                            Author newAuth = new Author();
                            newAuth.setName(finalAName);
                            newAuth.setSlug(generateSlug(finalAName));
                            return authorRepository.save(newAuth);
                        });
                        if (!authorsToSet.contains(auth)) {
                            authorsToSet.add(auth);
                        }
                    }
                }
            }
            book.setAuthors(authorsToSet);
            
            bookRepository.save(book);
        });
        redirectAttributes.addFlashAttribute("successMsg", "Cập nhật sách thành công!");
        return "redirect:/admin/books";
    }

    @PostMapping("/books/toggle/{id}")
    @Transactional
    public String toggleBook(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        bookRepository.findById(id).ifPresent(book -> {
            book.setIsActive(!Boolean.TRUE.equals(book.getIsActive()));
            bookRepository.save(book);
            redirectAttributes.addFlashAttribute("successMsg",
                    Boolean.TRUE.equals(book.getIsActive()) ? "Đã hiện sách." : "Đã ẩn sách.");
        });
        return "redirect:/admin/books";
    }

    @PostMapping("/books/delete/{id}")
    @Transactional
    public String deleteBook(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        bookRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa sách!");
        return "redirect:/admin/books";
    }

    // ===================== ORDERS =====================
    @GetMapping("/orders")
    public String ordersList(@RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false, defaultValue = "desc") String sort,
            Model model) {

        // Parse status
        OrderStatus orderStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                orderStatus = OrderStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
            }
        }

        // Parse dates
        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay().minusNanos(1) : null;

        // Parse keyword → id or name search
        Long searchId = null;
        String searchName = keyword != null ? keyword.trim() : "";
        if (!searchName.isEmpty()) {
            if (searchName.toUpperCase().startsWith("ORD")) {
                try {
                    searchId = Long.parseLong(searchName.substring(3));
                } catch (NumberFormatException e) {
                }
            } else if (searchName.matches("\\d+")) {
                searchId = Long.parseLong(searchName);
            }
        }

        // Load all orders from DB
        boolean ascending = "asc".equalsIgnoreCase(sort);
        Sort.Direction dir = ascending ? Sort.Direction.ASC : Sort.Direction.DESC;
        java.util.List<Order> allOrders;
        if (orderStatus != null) {
            allOrders = orderRepository.findByStatus(orderStatus,
                    org.springframework.data.domain.PageRequest.of(0, Integer.MAX_VALUE, Sort.by(dir, "createdAt")))
                    .getContent();
        } else {
            allOrders = orderRepository.findAll(Sort.by(dir, "createdAt"));
        }

        // Apply in-memory filters
        final Long finalSearchId = searchId;
        final String finalSearchName = searchName;
        java.util.List<Order> filtered = allOrders.stream().filter(o -> {
            // Date filter
            if (startDateTime != null && o.getCreatedAt() != null && o.getCreatedAt().isBefore(startDateTime))
                return false;
            if (endDateTime != null && o.getCreatedAt() != null && o.getCreatedAt().isAfter(endDateTime))
                return false;
            // Keyword filter
            if (!finalSearchName.isEmpty()) {
                boolean matchId = finalSearchId != null && o.getId().equals(finalSearchId);
                boolean matchName = false;
                if (o.getUser() != null) {
                    String full = ((o.getUser().getFirstName() != null ? o.getUser().getFirstName() : "") + " " +
                            (o.getUser().getLastName() != null ? o.getUser().getLastName() : "") + " " +
                            (o.getUser().getEmail() != null ? o.getUser().getEmail() : "")).toLowerCase();
                    matchName = full.contains(finalSearchName.toLowerCase());
                }
                if (!matchId && !matchName)
                    return false;
            }
            return true;
        }).collect(java.util.stream.Collectors.toList());

        // Paginate the filtered list manually
        int pageSize = 15;
        int totalItems = filtered.size();
        int totalPages = (int) Math.ceil((double) totalItems / pageSize);
        int currentPage = Math.min(page, Math.max(0, totalPages - 1));
        int fromIndex = currentPage * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalItems);
        java.util.List<Order> pageContent = fromIndex <= toIndex ? filtered.subList(fromIndex, toIndex)
                : java.util.List.of();

        org.springframework.data.domain.Page<Order> ordersPage = new org.springframework.data.domain.PageImpl<>(
                pageContent,
                org.springframework.data.domain.PageRequest.of(currentPage, pageSize),
                totalItems);

        model.addAttribute("ordersPage", ordersPage);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("allStatuses", OrderStatus.values());
        model.addAttribute("activeMenu", "orders");
        return "admin/orders";
    }

    @GetMapping("/orders/{id}")
    @Transactional
    public String orderDetail(@PathVariable Long id, Model model) {
        Optional<Order> orderOpt = orderRepository.findById(id);
        if (orderOpt.isEmpty())
            return "redirect:/admin/orders";
        Order order = orderOpt.get();
        // Force-load lazy collections
        order.getItems().size();
        model.addAttribute("order", order);
        model.addAttribute("allStatuses", OrderStatus.values());
        model.addAttribute("activeMenu", "orders");
        return "admin/order-detail";
    }

    @PostMapping("/orders/{id}/update")
    @Transactional
    public String updateOrder(@PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String note,
            RedirectAttributes redirectAttributes) {
        orderRepository.findById(id).ifPresent(order -> {
            try {
                OrderStatus newStatus = OrderStatus.valueOf(status);
                if (order.getStatus() != newStatus) {
                    order.setStatus(newStatus);
                    order.setNote(note);
                    orderRepository.save(order);
                    
                    com.bookstore.entity.Notification notif = new com.bookstore.entity.Notification(
                        order.getUser(),
                        "Cập nhật trạng thái đơn hàng",
                        "Đơn hàng #" + order.getId() + " của bạn đã chuyển sang trạng thái: " + newStatus.name()
                    );
                    notificationRepository.save(notif);
                } else {
                    order.setNote(note);
                    orderRepository.save(order);
                }
                redirectAttributes.addFlashAttribute("successMsg", "Cập nhật đơn hàng #" + id + " thành công!");
            } catch (IllegalArgumentException e) {
                redirectAttributes.addFlashAttribute("errorMsg", "Trạng thái không hợp lệ!");
            }
        });
        return "redirect:/admin/orders/" + id;
    }

    @PostMapping("/orders/{id}/status")
    @Transactional
    public String updateOrderStatus(@PathVariable Long id,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {
        orderRepository.findById(id).ifPresent(order -> {
            try {
                OrderStatus newStatus = OrderStatus.valueOf(status);
                if (order.getStatus() != newStatus) {
                    order.setStatus(newStatus);
                    orderRepository.save(order);
                    
                    com.bookstore.entity.Notification notif = new com.bookstore.entity.Notification(
                        order.getUser(),
                        "Cập nhật trạng thái đơn hàng",
                        "Đơn hàng #" + order.getId() + " của bạn đã chuyển sang trạng thái: " + newStatus.name()
                    );
                    notificationRepository.save(notif);
                }
                redirectAttributes.addFlashAttribute("successMsg",
                        "Cập nhật trạng thái đơn hàng #" + id + " thành công!");
            } catch (IllegalArgumentException e) {
                redirectAttributes.addFlashAttribute("errorMsg", "Trạng thái không hợp lệ!");
            }
        });
        return "redirect:/admin/orders";
    }

    @Autowired
    private TransactionRepository transactionRepository;

    // ===================== TRANSACTIONS =====================
    @GetMapping("/transactions")
    @Transactional
    public String transactionList(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) String method,
                                  @RequestParam(defaultValue = "desc") String sort,
                                  Model model) {
        
        List<Order> allOrders = orderRepository.findAll();
        List<Transaction> allTxs = transactionRepository.findAll();
        java.util.Set<Long> txOrderIds = allTxs.stream()
                .filter(t -> t.getOrder() != null)
                .map(t -> t.getOrder().getId())
                .collect(java.util.stream.Collectors.toSet());

        for (Order o : allOrders) {
            if (!txOrderIds.contains(o.getId())) {
                Transaction tx = new Transaction();
                tx.setOrder(o);
                tx.setAmount(o.getTotalAmount());
                tx.setPaymentMethod(o.getPaymentMethod());
                tx.setTransactionDate(o.getCreatedAt() != null ? o.getCreatedAt() : java.time.LocalDateTime.now());
                if (o.getPaymentMethod() == PaymentMethod.VNPAY) {
                    tx.setStatus(TransactionStatus.SUCCESS);
                } else if (o.getStatus() == OrderStatus.DELIVERED) {
                    tx.setStatus(TransactionStatus.SUCCESS);
                } else if (o.getStatus() == OrderStatus.CANCELLED) {
                    tx.setStatus(TransactionStatus.FAILED);
                } else {
                    tx.setStatus(TransactionStatus.PENDING);
                }
                transactionRepository.save(tx);
            }
        }

        List<Transaction> txList = transactionRepository.findAllWithOrderAndUser();

        if (status != null && !status.isEmpty()) {
            try {
                TransactionStatus ts = TransactionStatus.valueOf(status);
                txList = txList.stream().filter(t -> t.getStatus() == ts).collect(java.util.stream.Collectors.toList());
            } catch (Exception ignored) {}
        }
        if (method != null && !method.isEmpty()) {
            try {
                PaymentMethod pm = PaymentMethod.valueOf(method);
                txList = txList.stream().filter(t -> t.getPaymentMethod() == pm).collect(java.util.stream.Collectors.toList());
            } catch (Exception ignored) {}
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.toLowerCase().trim();
            txList = txList.stream().filter(t -> {
                String orderId = String.valueOf(t.getOrder().getId());
                String txId = String.valueOf(t.getId());
                String customer = t.getOrder().getUser() != null && t.getOrder().getUser().getFullName() != null 
                                  ? t.getOrder().getUser().getFullName().toLowerCase() : "";
                return orderId.contains(kw) || txId.contains(kw) || customer.contains(kw);
            }).collect(java.util.stream.Collectors.toList());
        }

        if ("asc".equals(sort)) {
            txList.sort((a, b) -> a.getId().compareTo(b.getId()));
        }

        int pageSize = 15;
        int totalItems = txList.size();
        int totalPages = (int) Math.ceil((double) totalItems / pageSize);
        int currentPage = Math.min(page, Math.max(0, totalPages - 1));
        int fromIndex = currentPage * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalItems);
        java.util.List<Transaction> pageContent = fromIndex <= toIndex ? txList.subList(fromIndex, toIndex) : java.util.List.of();
        
        org.springframework.data.domain.Page<Transaction> txPage = new org.springframework.data.domain.PageImpl<>(
                pageContent,
                org.springframework.data.domain.PageRequest.of(currentPage, pageSize),
                totalItems);

        model.addAttribute("txPage", txPage);
        model.addAttribute("allStatuses", TransactionStatus.values());
        model.addAttribute("allMethods", java.util.Arrays.asList(PaymentMethod.COD, PaymentMethod.VNPAY));
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedMethod", method);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("activeMenu", "transactions");
        
        return "admin/transactions";
    }

    @PostMapping("/transactions/{id}/confirm")
    @Transactional
    public String confirmTransaction(@PathVariable Long id, RedirectAttributes ra) {
        transactionRepository.findById(id).ifPresent(tx -> {
            if (tx.getPaymentMethod() == PaymentMethod.VNPAY) {
                ra.addFlashAttribute("errorMsg", "Giao dịch VNPay tự động thành công, không thể sửa đổi!");
                return;
            }
            tx.setStatus(TransactionStatus.SUCCESS);
            transactionRepository.save(tx);
            if (tx.getOrder() != null) {
                if (tx.getPaymentMethod() == PaymentMethod.COD) {
                    tx.getOrder().setStatus(OrderStatus.DELIVERED);
                } else {
                    tx.getOrder().setStatus(OrderStatus.PROCESSING);
                }
                orderRepository.save(tx.getOrder());
            }
            ra.addFlashAttribute("successMsg", "Xác nhận thanh toán #TR" + String.format("%05d", id) + " thành công!");
        });
        return "redirect:/admin/transactions";
    }

    @PostMapping("/transactions/{id}/fail")
    @Transactional
    public String failTransaction(@PathVariable Long id, RedirectAttributes ra) {
        transactionRepository.findById(id).ifPresent(tx -> {
            if (tx.getPaymentMethod() == PaymentMethod.VNPAY) {
                ra.addFlashAttribute("errorMsg", "Giao dịch VNPay tự động thành công, không thể chuyển sang thất bại!");
                return;
            }
            tx.setStatus(TransactionStatus.FAILED);
            transactionRepository.save(tx);
            if (tx.getOrder() != null && tx.getPaymentMethod() == PaymentMethod.COD) {
                tx.getOrder().setStatus(OrderStatus.CANCELLED);
                orderRepository.save(tx.getOrder());
            }
            ra.addFlashAttribute("successMsg", "Đã đánh dấu thất bại giao dịch #TR" + String.format("%05d", id));
        });
        return "redirect:/admin/transactions";
    }

    // ===================== USERS =====================
    @GetMapping("/users")
    public String usersList(@RequestParam(defaultValue = "0") int page, 
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String role,
                            Model model) {
        List<User> allUsers = userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        
        final String searchKw = keyword != null ? keyword.trim().toLowerCase() : "";
        UserRole targetRole = null;
        if (role != null && !role.isBlank()) {
            try { targetRole = UserRole.valueOf(role); } catch (Exception e) {}
        }
        final UserRole finalRole = targetRole;

        List<User> filtered = allUsers.stream().filter(u -> {
            if (finalRole != null && u.getRole() != finalRole) return false;
            if (!searchKw.isEmpty()) {
                String full = ((u.getFirstName() != null ? u.getFirstName() : "") + " " +
                               (u.getLastName() != null ? u.getLastName() : "") + " " +
                               (u.getEmail() != null ? u.getEmail() : "")).toLowerCase();
                if (!full.contains(searchKw)) return false;
            }
            return true;
        }).collect(java.util.stream.Collectors.toList());

        int pageSize = 15;
        int totalItems = filtered.size();
        int totalPages = (int) Math.ceil((double) totalItems / pageSize);
        int currentPage = Math.min(page, Math.max(0, totalPages - 1));
        int fromIndex = currentPage * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalItems);
        List<User> pageContent = fromIndex <= toIndex ? filtered.subList(fromIndex, toIndex) : List.of();

        Page<User> usersPage = new org.springframework.data.domain.PageImpl<>(
                pageContent,
                PageRequest.of(currentPage, pageSize),
                totalItems);

        model.addAttribute("usersPage", usersPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRole", role);
        model.addAttribute("allRoles", UserRole.values());
        model.addAttribute("activeMenu", "users");
        return "admin/users";
    }

    @PostMapping("/users/{id}/edit")
    @Transactional
    public String editUser(@PathVariable Long id,
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam(required = false) String phone,
            @RequestParam String role,
            RedirectAttributes redirectAttributes) {
        userRepository.findById(id).ifPresent(user -> {
            try {
                user.setFirstName(firstName);
                user.setLastName(lastName);
                user.setPhone(phone);
                user.setRole(UserRole.valueOf(role));
                userRepository.save(user);
                redirectAttributes.addFlashAttribute("successMsg", "Đã cập nhật thông tin cho " + user.getEmail());
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("errorMsg", "Cập nhật thất bại: " + e.getMessage());
            }
        });
        return "redirect:/admin/users";
    }

    @PostMapping("/users/add")
    @Transactional
    public String addUser(@RequestParam String email,
            @RequestParam String password,
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam(required = false) String phone,
            @RequestParam(defaultValue = "CUSTOMER") String role,
            RedirectAttributes redirectAttributes) {
        if (userRepository.findByEmail(email).isPresent()) {
            redirectAttributes.addFlashAttribute("errorMsg", "Email đã tồn tại!");
        } else {
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(password));
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setPhone(phone);
            try {
                user.setRole(UserRole.valueOf(role));
            } catch (Exception e) {
                user.setRole(UserRole.CUSTOMER);
            }
            userRepository.save(user);
            redirectAttributes.addFlashAttribute("successMsg", "Tạo tài khoản thành công!");
        }
        return "redirect:/admin/users";
    }

    // ===================== CATEGORIES =====================
    @GetMapping("/categories")
    public String categoriesList(@RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, 10,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id"));
        org.springframework.data.domain.Page<Category> categoryPage;

        if (keyword != null && !keyword.isBlank()) {
            categoryPage = categoryRepository.findByNameContainingIgnoreCase(keyword.trim(), pageable);
            model.addAttribute("keyword", keyword.trim());
        } else {
            categoryPage = categoryRepository.findAll(pageable);
        }

        java.util.Map<Long, Long> bookCounts = new java.util.HashMap<>();
        java.util.Map<Long, List<Long>> categoryBooks = new java.util.HashMap<>();
        for (Category cat : categoryPage.getContent()) {
            bookCounts.put(cat.getId(), bookRepository.countByCategoriesId(cat.getId()));
            List<Book> books = bookRepository.findByCategoriesId(cat.getId());
            categoryBooks.put(cat.getId(), books.stream().map(Book::getId).collect(java.util.stream.Collectors.toList()));
        }

        model.addAttribute("allBooks", bookRepository.findAll());
        model.addAttribute("categoryBooks", categoryBooks);
        model.addAttribute("categories", categoryPage.getContent());
        model.addAttribute("categoriesPage", categoryPage);
        model.addAttribute("bookCounts", bookCounts);
        model.addAttribute("activeMenu", "categories");
        return "admin/categories";
    }

    @PostMapping("/categories/add")
    @Transactional
    public String addCategory(@RequestParam String name,
            @RequestParam(required = false) String slug,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) List<Long> bookIds,
            RedirectAttributes redirectAttributes) {
        if (slug == null || slug.isBlank()) {
            slug = generateSlug(name);
        }
        if (categoryRepository.findBySlug(slug) != null) {
            redirectAttributes.addFlashAttribute("errorMsg",
                    "Tên danh mục này tạo ra đường dẫn bị trùng lặp, vui lòng chọn tên khác!");
        } else {
            Category cat = new Category();
            cat.setName(name);
            cat.setSlug(slug);
            cat.setDescription(description);
            categoryRepository.save(cat);
            
            if (bookIds != null && !bookIds.isEmpty()) {
                List<Book> selectedBooks = bookRepository.findAllById(bookIds);
                for (Book b : selectedBooks) {
                    if (!b.getCategories().contains(cat)) {
                        b.getCategories().add(cat);
                        bookRepository.save(b);
                    }
                }
            }
            
            redirectAttributes.addFlashAttribute("successMsg", "Thêm danh mục \"" + name + "\" thành công!");
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/edit/{id}")
    @Transactional
    public String editCategory(@PathVariable Long id,
            @RequestParam String name,
            @RequestParam(required = false) String slug,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) List<Long> bookIds,
            RedirectAttributes redirectAttributes) {
        if (slug == null || slug.isBlank()) {
            slug = generateSlug(name);
        }
        final String finalSlug = slug;
        categoryRepository.findById(id).ifPresent(cat -> {
            Category existingCatWithSlug = categoryRepository.findBySlug(finalSlug);
            if (existingCatWithSlug != null && !existingCatWithSlug.getId().equals(cat.getId())) {
                redirectAttributes.addFlashAttribute("errorMsg", "Tên danh mục này tạo ra đường dẫn bị trùng lặp!");
            } else {
                cat.setName(name);
                cat.setSlug(finalSlug);
                cat.setDescription(description);
                categoryRepository.save(cat);
                
                // Update books
                List<Book> currentBooks = bookRepository.findByCategoriesId(cat.getId());
                for (Book b : currentBooks) {
                    b.getCategories().remove(cat);
                    bookRepository.save(b);
                }
                if (bookIds != null && !bookIds.isEmpty()) {
                    List<Book> selectedBooks = bookRepository.findAllById(bookIds);
                    for (Book b : selectedBooks) {
                        if (!b.getCategories().contains(cat)) {
                            b.getCategories().add(cat);
                            bookRepository.save(b);
                        }
                    }
                }
                
                redirectAttributes.addFlashAttribute("successMsg", "Cập nhật danh mục thành công!");
            }
        });
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/delete/{id}")
    @Transactional
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        categoryRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa danh mục!");
        return "redirect:/admin/categories";
    }

    private String generateSlug(String input) {
        if (input == null || input.isEmpty())
            return "";
        String normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD);
        String slug = normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        slug = slug.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug;
    }
}
