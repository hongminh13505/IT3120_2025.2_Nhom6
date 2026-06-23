package com.bookstore.config;

import com.bookstore.entity.*;
import com.bookstore.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private CategoryRepository categoryRepo;
    @Autowired
    private AuthorRepository authorRepo;
    @Autowired
    private PublisherRepository publisherRepo;
    @Autowired
    private BookRepository bookRepo;
    @Autowired
    private FlashSaleRepository flashSaleRepo;
    @Autowired
    private FlashSaleItemRepository flashSaleItemRepo;
    @Autowired
    private ReviewRepository reviewRepo;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CouponRepository couponRepo;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private OrderRepository orderRepo;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Fix null roles for any existing users
        userRepository.findAll().forEach(u -> {
            if (u.getRole() == null) {
                u.setRole(UserRole.CUSTOMER);
                userRepository.save(u);
                System.out.println("Fixed null role for user: " + u.getEmail());
            }
        });

        // Ensure admin account exists with correct role
        User admin = userRepository.findByEmail("admin@bookspace.vn").orElse(new User());
        admin.setEmail("admin@bookspace.vn");
        if (admin.getPasswordHash() == null)
            admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setFirstName("Admin");
        admin.setLastName("BookSpace");
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);

        // Ensure customer account exists with correct role
        User customer = userRepository.findByEmail("customer@bookspace.vn").orElse(new User());
        customer.setEmail("customer@bookspace.vn");
        if (customer.getPasswordHash() == null)
            customer.setPasswordHash(passwordEncoder.encode("customer123"));
        customer.setFirstName("Khách");
        customer.setLastName("Hàng");
        customer.setRole(UserRole.CUSTOMER);
        userRepository.save(customer);
    }

    private Category seedCategory(String name, String slug) {
        Category cat = new Category();
        cat.setName(name);
        cat.setSlug(slug);
        return categoryRepo.save(cat);
    }

    private Author seedAuthor(String name, String slug) {
        Author auth = new Author();
        auth.setName(name);
        auth.setSlug(slug + "-" + System.currentTimeMillis());
        auth.setBio("Tiểu sử nổi tiếng của " + name);
        return authorRepo.save(auth);
    }

    private Publisher seedPublisher(String name, String slug) {
        Publisher pub = new Publisher();
        pub.setName(name);
        pub.setSlug(slug + "-" + System.currentTimeMillis());
        pub.setLogoUrl("https://placehold.co/200x120/ffffff/333333?text=" + name.replace(" ", "+"));
        return publisherRepo.save(pub);
    }

    private Book seedBook(String title, String slug, String isbn, BigDecimal basePrice, BigDecimal salePrice,
            String img, String description, List<Category> cats, List<Author> authors, Publisher pub) {
        Book book = new Book();
        book.setTitle(title);
        book.setSlug(slug);
        book.setIsbn(isbn);
        book.setBasePrice(basePrice);
        book.setSalePrice(salePrice);
        book.setCoverImageUrl(img);
        book.setDescription(description);
        book.setStockQuantity(100);
        book.setIsActive(true);
        book.setPublicationDate(LocalDate.now());
        book.setPublisher(pub);
        book.setCategories(cats);
        book.setAuthors(authors);
        return bookRepo.save(book);
    }

    private void seedFlashSale(List<Book> books) {
        FlashSale sale = new FlashSale();
        sale.setTitle("FLASH SALE TRONG NGÀY");
        sale.setStartTime(LocalDateTime.now());
        sale.setEndTime(LocalDateTime.now().plusHours(24));
        sale.setIsActive(true);
        sale = flashSaleRepo.save(sale);

        for (Book book : books) {
            FlashSaleItem item = new FlashSaleItem();
            item.setFlashSale(sale);
            item.setBook(book);
            // Flash sale price 20% off from sale price
            item.setFlashPrice(book.getSalePrice().multiply(BigDecimal.valueOf(0.8)));
            item.setStockLimit(20);
            item.setSoldCount(2);
            flashSaleItemRepo.save(item);
        }
    }

    private void seedCoupons() {
        Coupon c1 = new Coupon();
        c1.setCode("GIAM70K");
        c1.setType(DiscountType.FIXED_AMOUNT);
        c1.setValue(BigDecimal.valueOf(70000));
        c1.setMinOrderValue(BigDecimal.valueOf(999000));
        c1.setStartDate(LocalDateTime.now());
        c1.setEndDate(LocalDateTime.now().plusYears(1));
        c1.setIsActive(true);
        couponRepo.save(c1);

        Coupon c2 = new Coupon();
        c2.setCode("GIAM30K");
        c2.setType(DiscountType.FIXED_AMOUNT);
        c2.setValue(BigDecimal.valueOf(30000));
        c2.setMinOrderValue(BigDecimal.valueOf(499000));
        c2.setStartDate(LocalDateTime.now());
        c2.setEndDate(LocalDateTime.now().plusYears(1));
        c2.setIsActive(true);
        couponRepo.save(c2);
    }

    private void seedSampleReviews(User admin, Book b1, Book b2) {
        Review r1 = new Review();
        r1.setBook(b1);
        r1.setUser(admin);
        r1.setRating(5);
        r1.setComment("Quyển sách mà mình tìm kiếm bấy lâu nay. Đọc cực kỳ hay và thấm.");
        r1.setCreatedAt(LocalDateTime.now());
        r1.setIsVisible(true);
        reviewRepo.save(r1);
        Review r2 = new Review();
        r2.setBook(b1);
        r2.setUser(admin);
        r2.setRating(4);
        r2.setComment("Giao hàng siêu tốc, sách bọc kỹ. Nội dung sâu sắc nhưng đoạn đầu hơi dài dòng.");
        r2.setCreatedAt(LocalDateTime.now());
        r2.setIsVisible(true);
        reviewRepo.save(r2);
        Review r3 = new Review();
        r3.setBook(b2);
        r3.setUser(admin);
        r3.setRating(5);
        r3.setComment("Rất lôi cuốn, trinh thám tâm lý đỉnh cao. Chắc chắn sẽ mua thêm sách của tác giả này.");
        r3.setCreatedAt(LocalDateTime.now());
        r3.setIsVisible(true);
        reviewRepo.save(r3);
    }
}
