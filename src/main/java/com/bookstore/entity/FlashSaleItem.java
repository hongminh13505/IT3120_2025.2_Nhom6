package com.bookstore.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "flash_sale_items")
public class FlashSaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flash_sale_id", nullable = false)
    private FlashSale flashSale;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(name = "flash_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal flashPrice;

    @Column(name = "stock_limit")
    private Integer stockLimit;

    @Column(name = "sold_count")
    private Integer soldCount = 0;

    public FlashSaleItem() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public FlashSale getFlashSale() { return flashSale; }
    public void setFlashSale(FlashSale flashSale) { this.flashSale = flashSale; }

    public Book getBook() { return book; }
    public void setBook(Book book) { this.book = book; }

    public BigDecimal getFlashPrice() { return flashPrice; }
    public void setFlashPrice(BigDecimal flashPrice) { this.flashPrice = flashPrice; }

    public Integer getStockLimit() { return stockLimit; }
    public void setStockLimit(Integer stockLimit) { this.stockLimit = stockLimit; }

    public Integer getSoldCount() { return soldCount; }
    public void setSoldCount(Integer soldCount) { this.soldCount = soldCount; }

    @Transient
    public Integer getDiscountPercentage() {
        if (book == null || book.getBasePrice() == null || flashPrice == null 
            || book.getBasePrice().compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        BigDecimal discount = book.getBasePrice().subtract(flashPrice);
        BigDecimal percentage = discount.divide(book.getBasePrice(), 2, java.math.RoundingMode.HALF_UP)
                                        .multiply(new BigDecimal(100));
        return percentage.intValue();
    }

    @Transient
    public Integer getSoldPercentage() {
        if (stockLimit == null || stockLimit == 0) return 0;
        return Math.min(100, (soldCount * 100) / stockLimit);
    }
}
