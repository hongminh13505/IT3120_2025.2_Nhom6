package com.bookstore.model;

import com.bookstore.entity.Book;

public class CartItem {
    private Book book;
    private int quantity;
    private java.math.BigDecimal currentPrice;

    public CartItem() {
    }

    public CartItem(Book book, int quantity) {
        this.book = book;
        this.quantity = quantity;
    }

    public Book getBook() {
        return book;
    }

    public void setBook(Book book) {
        this.book = book;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public java.math.BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(java.math.BigDecimal currentPrice) {
        this.currentPrice = currentPrice;
    }
}
