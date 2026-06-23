package com.bookstore.service;

import com.bookstore.entity.Book;
import com.bookstore.model.CartItem;
import com.bookstore.repository.BookRepository;
import com.bookstore.entity.Coupon;
import com.bookstore.repository.CouponRepository;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@SessionScope
public class CartService {
    private List<CartItem> items = new ArrayList<>();
    private String appliedPromoCode = null;
    
    @Autowired
    private BookRepository bookRepository;
    
    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private com.bookstore.repository.FlashSaleRepository flashSaleRepository;

    public java.math.BigDecimal getActualPrice(Book book) {
        List<com.bookstore.entity.FlashSale> activeSales = flashSaleRepository.findActiveFlashSalesWithItems(LocalDateTime.now());
        if (!activeSales.isEmpty()) {
            for (com.bookstore.entity.FlashSaleItem fsItem : activeSales.get(0).getItems()) {
                if (fsItem.getBook().getId().equals(book.getId()) && fsItem.getSoldCount() < fsItem.getStockLimit()) {
                    return fsItem.getFlashPrice();
                }
            }
        }
        return book.getSalePrice();
    }

    public void addToCart(Long bookId, int quantity) {
        Optional<CartItem> existingItem = items.stream()
                .filter(item -> item.getBook().getId().equals(bookId))
                .findFirst();

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(existingItem.get().getQuantity() + quantity);
        } else {
            bookRepository.findById(bookId).ifPresent(book -> {
                items.add(new CartItem(book, quantity));
            });
        }
    }

    public void removeFromCart(Long bookId) {
        items.removeIf(item -> item.getBook().getId().equals(bookId));
    }

    public void updateQuantity(Long bookId, int quantity) {
        items.stream()
                .filter(item -> item.getBook().getId().equals(bookId))
                .findFirst()
                .ifPresent(item -> item.setQuantity(quantity));
    }

    public List<CartItem> getItems() {
        for (CartItem item : items) {
            item.setCurrentPrice(getActualPrice(item.getBook()));
        }
        return items;
    }

    public double getTotal() {
        return getItems().stream()
                .mapToDouble(item -> item.getCurrentPrice().doubleValue() * item.getQuantity())
                .sum();
    }

    public void setAppliedPromoCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            this.appliedPromoCode = null;
        } else {
            this.appliedPromoCode = code;
        }
    }

    public double getDiscountAmount() {
        if (appliedPromoCode == null) return 0;
        
        Optional<Coupon> couponOpt = couponRepository.findByCode(appliedPromoCode);
        if (!couponOpt.isPresent()) return 0;
        
        Coupon coupon = couponOpt.get();
        if (!coupon.getIsActive() || coupon.getEndDate().isBefore(LocalDateTime.now())) {
            return 0; // inactive or expired
        }
        
        double subtotal = getTotal();
        if (coupon.getMinOrderValue() != null && subtotal < coupon.getMinOrderValue().doubleValue()) {
            return 0; // minimum order not met
        }
        
        double discount = 0;
        if ("PERCENTAGE".equals(coupon.getType().name())) {
            discount = subtotal * (coupon.getValue().doubleValue() / 100.0);
            if (coupon.getMaxDiscountAmount() != null && discount > coupon.getMaxDiscountAmount().doubleValue()) {
                discount = coupon.getMaxDiscountAmount().doubleValue();
            }
        } else {
            discount = coupon.getValue().doubleValue();
        }
        
        // Cap the discount at the final total before discount to avoid negative total
        double grossTotal = subtotal * 1.1; // Total + VAT
        if (discount > grossTotal) {
            discount = grossTotal;
        }
        
        return discount;
    }

    public double getFinalTotal() {
        return getTotal() + (getTotal() * 0.1) - getDiscountAmount();
    }

    public void clearCart() {
        items.clear();
        appliedPromoCode = null;
    }
}
